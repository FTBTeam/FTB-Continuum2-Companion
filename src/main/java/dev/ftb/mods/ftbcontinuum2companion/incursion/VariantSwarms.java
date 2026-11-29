package dev.ftb.mods.ftbcontinuum2companion.incursion;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import dev.ftb.mods.ftbcontinuum2companion.incursion.variant.TemporalVariant;
import dev.ftb.mods.ftbcontinuum2companion.incursion.variant.VariantConfig;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class VariantSwarms {
    private static final int ARRIVAL_INTERVAL = 6;
    private static final int CLOSE_DELAY = 60;
    private static final Map<UUID, Profile> PROFILES = new ConcurrentHashMap<>();
    private static final List<Swarm> SWARMS = new ArrayList<>();

    private VariantSwarms() {}

    record Profile(UUID id, String name, Property textures) {}

    private static final class Swarm {
        final ResourceKey<Level> dimension;
        final Vec3 spot;
        final UUID door;
        final Deque<UUID> queue;
        long next;

        Swarm(ResourceKey<Level> dimension, Vec3 spot, UUID door, Deque<UUID> queue, long next) {
            this.dimension = dimension;
            this.spot = spot;
            this.door = door;
            this.queue = queue;
            this.next = next;
        }
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(VariantSwarms::onTick);
        NeoForge.EVENT_BUS.addListener(VariantSwarms::onLogin);
        NeoForge.EVENT_BUS.addListener(VariantSwarms::onStopping);
    }

    public static boolean enabled() {
        return VariantConfig.ENABLED.get();
    }

    static boolean start(MinecraftServer server, ServerPlayer player, boolean forced) {
        ServerLevel level = player.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        Vec3 spot = TemporalPatrols.findDoorSpot(level, player, forced);
        if (spot == null) {
            return false;
        }
        List<UUID> team = teamOf(server, player);
        warm(server, team);
        int count = Mth.nextInt(
                player.getRandom(),
                VariantConfig.SWARM_MIN.get(),
                Math.max(VariantConfig.SWARM_MIN.get(), VariantConfig.SWARM_MAX.get()));
        Deque<UUID> queue = new ArrayDeque<>();
        for (int i = 0; i < count; i++) {
            queue.add(team.get(player.getRandom().nextInt(team.size())));
        }
        float yaw = (float) (Mth.atan2(player.getZ() - spot.z, player.getX() - spot.x) * Mth.RAD_TO_DEG) - 90.0F;
        UUID door = null;
        if (TemporalPatrols.tempad()) {
            Entity opened = TempadDoors.open(level, spot, yaw);
            door = opened.getUUID();
        } else {
            level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.PORTAL_TRIGGER, SoundSource.HOSTILE, 0.8F, 1.4F);
        }
        SWARMS.add(new Swarm(level.dimension(), spot, door, queue, server.getTickCount() + 30));
        Component line =
                Component.translatable("message.continuum2.temporal_variants").withStyle(ChatFormatting.DARK_AQUA);
        for (ServerPlayer near : level.players()) {
            if (near == player || near.distanceToSqr(player) <= 32 * 32) {
                near.sendSystemMessage(line);
            }
        }
        return true;
    }

    private static List<UUID> teamOf(MinecraftServer server, ServerPlayer player) {
        List<UUID> out = new ArrayList<>();
        if (FTBTeamsAPI.api().isManagerLoaded()) {
            FTBTeamsAPI.api()
                    .getManager()
                    .getTeamForPlayer(player)
                    .map(Team::getMembers)
                    .ifPresent(out::addAll);
        }
        if (!out.contains(player.getUUID())) {
            out.add(player.getUUID());
        }
        return out;
    }

    private static void warm(MinecraftServer server, List<UUID> ids) {
        for (UUID id : ids) {
            ServerPlayer online = server.getPlayerList().getPlayer(id);
            if (online != null) {
                remember(online.getGameProfile());
                continue;
            }
            if (PROFILES.containsKey(id)) {
                continue;
            }
            String name = server.getProfileCache() == null
                    ? ""
                    : server.getProfileCache().get(id).map(GameProfile::getName).orElse("");
            PROFILES.put(id, new Profile(id, name, null));
            SkullBlockEntity.fetchGameProfile(id).thenAccept(found -> found.ifPresent(VariantSwarms::remember));
        }
    }

    private static void remember(GameProfile profile) {
        Property textures =
                profile.getProperties().get("textures").stream().findFirst().orElse(null);
        Profile old = PROFILES.get(profile.getId());
        if (textures == null && old != null && old.textures() != null) {
            return;
        }
        PROFILES.put(profile.getId(), new Profile(profile.getId(), profile.getName(), textures));
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getServer() != null) {
            warm(player.getServer(), teamOf(player.getServer(), player));
        }
    }

    private static void onStopping(ServerStoppingEvent event) {
        for (Swarm swarm : SWARMS) {
            closeDoor(event.getServer(), swarm);
        }
        SWARMS.clear();
    }

    private static void onTick(ServerTickEvent.Post event) {
        if (SWARMS.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        long now = server.getTickCount();
        Iterator<Swarm> it = SWARMS.iterator();
        while (it.hasNext()) {
            Swarm swarm = it.next();
            ServerLevel level = server.getLevel(swarm.dimension);
            if (level == null || level.getDifficulty() == Difficulty.PEACEFUL) {
                closeDoor(server, swarm);
                it.remove();
                continue;
            }
            if (now < swarm.next) {
                continue;
            }
            if (swarm.queue.isEmpty()) {
                closeDoor(server, swarm);
                it.remove();
                continue;
            }
            swarm.next = swarm.queue.size() == 1 ? now + CLOSE_DELAY : now + ARRIVAL_INTERVAL;
            arrive(level, swarm, swarm.queue.poll());
        }
    }

    private static void arrive(ServerLevel level, Swarm swarm, UUID source) {
        TemporalVariant variant = IncursionContent.TEMPORAL_VARIANT.get().create(level);
        if (variant == null) {
            return;
        }
        double ox = (level.random.nextDouble() - 0.5) * 1.2;
        double oz = (level.random.nextDouble() - 0.5) * 1.2;
        variant.moveTo(swarm.spot.x + ox, swarm.spot.y, swarm.spot.z + oz, level.random.nextFloat() * 360F, 0F);
        Profile profile = PROFILES.get(source);
        variant.copyFrom(source, profile == null ? "" : profile.name(), profile == null ? null : profile.textures());
        variant.finalizeSpawn(level, level.getCurrentDifficultyAt(variant.blockPosition()), MobSpawnType.EVENT, null);
        level.addFreshEntity(variant);
    }

    private static void closeDoor(MinecraftServer server, Swarm swarm) {
        ServerLevel level = server.getLevel(swarm.dimension);
        if (swarm.door != null && level != null) {
            Entity door = level.getEntity(swarm.door);
            if (door != null) {
                door.discard();
            }
        }
    }
}
