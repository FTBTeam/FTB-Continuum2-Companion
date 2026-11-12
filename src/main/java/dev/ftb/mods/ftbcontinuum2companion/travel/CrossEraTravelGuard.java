package dev.ftb.mods.ftbcontinuum2companion.travel;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import dev.ftb.mods.ftbcontinuum2companion.compat.curios.CuriosEraClear;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CrossEraTravelGuard {
    public static final String DENIED_KEY = "continuum2.travel.era_denied";
    public static final String RESPAWN_DENIED_KEY = "continuum2.travel.respawn_denied";
    public static final String BLOCKED_KEY = "continuum2.travel.dimension_blocked";

    private static final Logger LOGGER = LoggerFactory.getLogger(CrossEraTravelGuard.class);
    private static final long GRANT_TTL_TICKS = 200L;
    private static final Map<UUID, Grant> GRANTS = new ConcurrentHashMap<>();

    @Nullable
    private static Method neoSyncIsActive;

    private static boolean neoSyncResolved;

    private record Grant(ResourceLocation dimension, long expiresAtGameTime) {}

    private enum GrantVerdict {
        CONSUMED,
        NONE,
        EXPIRED,
        MISMATCH
    }

    private CrossEraTravelGuard() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(CrossEraTravelGuard::onTravel);
        NeoForge.EVENT_BUS.addListener(CrossEraTravelGuard::onRespawnPosition);
        NeoForge.EVENT_BUS.addListener(CrossEraTravelGuard::onLogout);
    }

    public static boolean grant(@Nullable Entity entity, @Nullable String dimension) {
        ResourceLocation id = dimension == null ? null : ResourceLocation.tryParse(dimension);
        if (entity == null || id == null) {
            return false;
        }
        GRANTS.put(entity.getUUID(), new Grant(id, entity.level().getGameTime() + GRANT_TTL_TICKS));
        LOGGER.info(
                "[travel] sanctioned cross-era travel for {} to {}",
                entity.getName().getString(),
                id);
        return true;
    }

    private static void onTravel(EntityTravelToDimensionEvent event) {
        Entity entity = event.getEntity();
        Level origin = entity.level();
        if (origin.isClientSide()) {
            return;
        }

        ResourceKey<Level> targetKey = event.getDimension();
        if (CompanionConfig.blockedDimensions().contains(targetKey.location().toString())) {
            event.setCanceled(true);
            if (entity instanceof ServerPlayer player) {
                player.sendSystemMessage(Component.translatable(BLOCKED_KEY).withStyle(ChatFormatting.RED));
            }
            LOGGER.info(
                    "[travel] blocked {} from entering {}, which is closed",
                    entity.getName().getString(),
                    targetKey.location());
            return;
        }

        if (!CompanionConfig.crossEraTravelGuard()) {
            return;
        }

        if (targetKey.equals(origin.dimension())) {
            return;
        }

        if (CompanionConfig.creativeBypassesEraGuard()
                && entity instanceof ServerPlayer player
                && (player.isCreative() || player.isSpectator())) {
            LOGGER.info(
                    "[travel] allowing {}-mode travel for {} to {}",
                    player.gameMode.getGameModeForPlayer().getName(),
                    player.getName().getString(),
                    targetKey.location());
            return;
        }

        if (CompanionConfig.travelEscapeExemptDimensions()
                .contains(origin.dimension().location().toString())) {
            return;
        }

        MinecraftServer server = origin.getServer();
        ServerLevel target = server == null ? null : server.getLevel(targetKey);
        if (isExempt(origin) || isExempt(target)) {
            return;
        }

        if (isNeoSyncTeleport()) {
            LOGGER.debug(
                    "[travel] allowing NeoSync sync teleport for {} to {}",
                    entity.getName().getString(),
                    targetKey.location());
            return;
        }

        GrantVerdict verdict = consumeGrant(entity, targetKey);
        if (verdict == GrantVerdict.CONSUMED) {
            return;
        }

        String originEra = EraChecks.eraOf(origin);
        String targetEra = EraChecks.eraOf(server, targetKey);
        if (Objects.equals(originEra, targetEra)) {
            return;
        }

        event.setCanceled(true);
        if (entity instanceof ServerPlayer player) {
            player.sendSystemMessage(Component.translatable(DENIED_KEY).withStyle(ChatFormatting.RED));
        }
        LOGGER.info(
                "[travel] blocked {} from {} ({}) to {} ({}); grant={}",
                entity.getName().getString(),
                origin.dimension().location(),
                describe(originEra),
                targetKey.location(),
                describe(targetEra),
                verdict);
    }

    private static void onRespawnPosition(PlayerRespawnPositionEvent event) {
        if (!CompanionConfig.crossEraTravelGuard()) {
            return;
        }

        Player entity = event.getEntity();
        Level origin = entity.level();
        if (origin.isClientSide()) {
            return;
        }

        ServerLevel target = event.getDimensionTransition().newLevel();
        if (target.dimension().equals(origin.dimension())) {
            return;
        }

        MinecraftServer server = origin.getServer();
        if (server == null || !server.getWorldData().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }

        if (CompanionConfig.creativeBypassesEraGuard()
                && entity instanceof ServerPlayer player
                && (player.isCreative() || player.isSpectator())) {
            LOGGER.info(
                    "[travel] allowing {}-mode respawn inventory for {} to {}",
                    player.gameMode.getGameModeForPlayer().getName(),
                    player.getName().getString(),
                    target.dimension().location());
            return;
        }

        if (CompanionConfig.travelEscapeExemptDimensions()
                .contains(origin.dimension().location().toString())) {
            return;
        }

        if (isExempt(origin) || isExempt(target)) {
            return;
        }

        String originEra = EraChecks.eraOf(origin);
        String targetEra = EraChecks.eraOf(target);
        if (Objects.equals(originEra, targetEra)) {
            return;
        }

        entity.getInventory().clearContent();
        if (ModList.get().isLoaded("curios")) {
            CuriosEraClear.clear(entity);
        }
        if (entity instanceof ServerPlayer player) {
            player.sendSystemMessage(Component.translatable(RESPAWN_DENIED_KEY).withStyle(ChatFormatting.RED));
        }
        LOGGER.info(
                "[travel] cleared keepInventory contents for {} respawning from {} ({}) to {} ({})",
                entity.getName().getString(),
                origin.dimension().location(),
                describe(originEra),
                target.dimension().location(),
                describe(targetEra));
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        GRANTS.remove(event.getEntity().getUUID());
    }

    private static boolean isNeoSyncTeleport() {
        if (!neoSyncResolved) {
            neoSyncResolved = true;
            if (ModList.get().isLoaded("neosync")) {
                try {
                    neoSyncIsActive = Class.forName("com.breakinblocks.neosync.api.SyncTeleport")
                            .getMethod("isActive");
                } catch (ReflectiveOperationException e) {
                    LOGGER.warn(
                            "[travel] this NeoSync build has no SyncTeleport API (needs 1.5.3+); shell syncs will be refused across eras",
                            e);
                }
            }
        }
        if (neoSyncIsActive == null) {
            return false;
        }
        try {
            return (Boolean) neoSyncIsActive.invoke(null);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    private static GrantVerdict consumeGrant(Entity entity, ResourceKey<Level> target) {
        Grant granted = GRANTS.get(entity.getUUID());
        if (granted == null) {
            return GrantVerdict.NONE;
        }
        if (entity.level().getGameTime() > granted.expiresAtGameTime()) {
            GRANTS.remove(entity.getUUID());
            return GrantVerdict.EXPIRED;
        }
        if (!granted.dimension().equals(target.location())) {
            return GrantVerdict.MISMATCH;
        }
        GRANTS.remove(entity.getUUID());
        return GrantVerdict.CONSUMED;
    }

    private static boolean isExempt(@Nullable Level level) {
        if (level == null) {
            return false;
        }
        ResourceLocation type = level.dimensionTypeRegistration()
                .unwrapKey()
                .map(ResourceKey::location)
                .orElse(null);
        return type != null && CompanionConfig.travelExemptDimensionTypes().contains(type.toString());
    }

    private static String describe(@Nullable String era) {
        return era == null ? EraChecks.UNANCHORED : era;
    }
}
