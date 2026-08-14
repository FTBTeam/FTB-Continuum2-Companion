package dev.ftb.mods.ftbcontinuum2companion.travel;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CrossEraTravelGuard {
    public static final String DENIED_KEY = "continuum2.travel.era_denied";

    private static final Logger LOGGER = LoggerFactory.getLogger(CrossEraTravelGuard.class);
    private static final long GRANT_TTL_TICKS = 200L;
    private static final Map<UUID, Grant> GRANTS = new ConcurrentHashMap<>();

    private record Grant(ResourceLocation dimension, long expiresAtGameTime) {
    }

    private CrossEraTravelGuard() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(CrossEraTravelGuard::onTravel);
        NeoForge.EVENT_BUS.addListener(CrossEraTravelGuard::onLogout);
    }

    public static boolean grant(@Nullable Entity entity, @Nullable String dimension) {
        ResourceLocation id = dimension == null ? null : ResourceLocation.tryParse(dimension);
        if (entity == null || id == null) {
            return false;
        }
        GRANTS.put(entity.getUUID(), new Grant(id, entity.level().getGameTime() + GRANT_TTL_TICKS));
        LOGGER.debug("[travel] sanctioned cross-era travel for {} to {}", entity.getName().getString(), id);
        return true;
    }

    private static void onTravel(EntityTravelToDimensionEvent event) {
        if (!CompanionConfig.crossEraTravelGuard()) {
            return;
        }

        Entity entity = event.getEntity();
        Level origin = entity.level();
        if (origin.isClientSide()) {
            return;
        }

        ResourceKey<Level> targetKey = event.getDimension();
        if (targetKey.equals(origin.dimension())) {
            return;
        }

        MinecraftServer server = origin.getServer();
        ServerLevel target = server == null ? null : server.getLevel(targetKey);
        if (isExempt(origin) || isExempt(target)) {
            return;
        }

        if (consumeGrant(entity, targetKey)) {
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
        LOGGER.debug("[travel] blocked {} from {} ({}) to {} ({})",
            entity.getName().getString(),
            origin.dimension().location(), describe(originEra),
            targetKey.location(), describe(targetEra));
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        GRANTS.remove(event.getEntity().getUUID());
    }

    private static boolean consumeGrant(Entity entity, ResourceKey<Level> target) {
        Grant granted = GRANTS.get(entity.getUUID());
        if (granted == null) {
            return false;
        }
        if (entity.level().getGameTime() > granted.expiresAtGameTime()) {
            GRANTS.remove(entity.getUUID());
            return false;
        }
        if (!granted.dimension().equals(target.location())) {
            return false;
        }
        GRANTS.remove(entity.getUUID());
        return true;
    }

    private static boolean isExempt(@Nullable Level level) {
        if (level == null) {
            return false;
        }
        ResourceLocation type = level.dimensionTypeRegistration().unwrapKey()
            .map(ResourceKey::location)
            .orElse(null);
        return type != null && CompanionConfig.travelExemptDimensionTypes().contains(type.toString());
    }

    private static String describe(@Nullable String era) {
        return era == null ? EraChecks.UNANCHORED : era;
    }
}
