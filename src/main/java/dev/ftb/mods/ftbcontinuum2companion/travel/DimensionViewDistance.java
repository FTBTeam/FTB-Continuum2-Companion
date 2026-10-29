package dev.ftb.mods.ftbcontinuum2companion.travel;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheRadiusPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DimensionViewDistance {
    private static final Logger LOGGER = LoggerFactory.getLogger(DimensionViewDistance.class);
    private static final int MIN = 2;
    private static final int MAX = 32;

    private DimensionViewDistance() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(
                ServerStartedEvent.class,
                event -> apply(event.getServer(), event.getServer().getPlayerList(), true));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> send(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, event -> send(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerRespawnEvent.class, event -> send(event.getEntity()));
    }

    public static void apply(MinecraftServer server, PlayerList players, boolean log) {
        Map<ResourceKey<Level>, Integer> overrides = overrides();
        if (overrides.isEmpty()) {
            return;
        }
        for (Map.Entry<ResourceKey<Level>, Integer> entry : overrides.entrySet()) {
            ServerLevel level = server.getLevel(entry.getKey());
            if (level == null) {
                if (log) {
                    LOGGER.warn(
                            "View distance set for {}, but no such dimension is loaded",
                            entry.getKey().location());
                }
                continue;
            }
            level.getChunkSource().setViewDistance(entry.getValue());
            if (log) {
                LOGGER.info(
                        "View distance in {} set to {} chunks; every other dimension uses {}",
                        entry.getKey().location(),
                        entry.getValue(),
                        players.getViewDistance());
            }
        }
        for (ServerPlayer player : players.getPlayers()) {
            send(player);
        }
    }

    private static void send(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || serverPlayer.connection == null) {
            return;
        }
        Map<ResourceKey<Level>, Integer> overrides = overrides();
        if (overrides.isEmpty()) {
            return;
        }
        int distance = overrides.getOrDefault(
                serverPlayer.level().dimension(),
                serverPlayer.server.getPlayerList().getViewDistance());
        serverPlayer.connection.send(new ClientboundSetChunkCacheRadiusPacket(distance));
    }

    private static Map<ResourceKey<Level>, Integer> overrides() {
        Map<ResourceKey<Level>, Integer> out = new LinkedHashMap<>();
        for (String entry : CompanionConfig.dimensionViewDistances()) {
            int split = entry.lastIndexOf('=');
            if (split < 0) {
                continue;
            }
            ResourceLocation id = ResourceLocation.tryParse(entry.substring(0, split));
            if (id == null) {
                continue;
            }
            try {
                int distance = Mth.clamp(Integer.parseInt(entry.substring(split + 1)), MIN, MAX);
                out.put(ResourceKey.create(Registries.DIMENSION, id), distance);
            } catch (NumberFormatException ignored) {
                continue;
            }
        }
        return out;
    }
}
