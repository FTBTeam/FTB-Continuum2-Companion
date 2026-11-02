package dev.ftb.mods.ftbcontinuum2companion.compat;

import com.breakinblocks.neosync.api.event.PlayerSyncEvents;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class ShellAugmentRefresh {
    private static final Set<UUID> PENDING = new LinkedHashSet<>();
    private static boolean oritech;
    private static boolean nautec;

    private ShellAugmentRefresh() {}

    public static void init() {
        oritech = ModList.get().isLoaded("oritech");
        nautec = ModList.get().isLoaded("nautec");
        if (!oritech && !nautec) {
            return;
        }
        NeoForge.EVENT_BUS.addListener(
                EventPriority.LOWEST,
                PlayerSyncEvents.StopSyncing.class,
                event -> queue(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener(
                EventPriority.LOWEST,
                PlayerEvent.PlayerChangeGameModeEvent.class,
                event -> queue(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, ShellAugmentRefresh::onServerTick);
    }

    private static void queue(UUID id) {
        PENDING.add(id);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        for (UUID id : PENDING.toArray(UUID[]::new)) {
            PENDING.remove(id);
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || player.isRemoved()) {
                continue;
            }
            if (oritech) {
                OritechRefresh.refresh(player);
            }
            if (nautec) {
                NautecRefresh.refresh(player);
            }
        }
    }

    private static final class OritechRefresh {
        private static void refresh(ServerPlayer player) {
            rearth.oritech.block.entity.augmenter.PlayerAugments.refreshActiveAugments(player);
        }
    }

    private static final class NautecRefresh {
        private static void refresh(ServerPlayer player) {
            com.breakinblocks.nautec.utils.AugmentHelper.restoreAugments(player);
        }
    }
}
