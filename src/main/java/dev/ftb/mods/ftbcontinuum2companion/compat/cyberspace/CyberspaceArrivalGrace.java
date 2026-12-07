package dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class CyberspaceArrivalGrace {
    private static final String CYBERSPACE_NAMESPACE = "cyberspace";
    private static final long GRACE_TICKS = 100L;
    private static final Map<UUID, Long> ARRIVALS = new ConcurrentHashMap<>();

    private CyberspaceArrivalGrace() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(CyberspaceArrivalGrace::onChangedDimension);
        NeoForge.EVENT_BUS.addListener(CyberspaceArrivalGrace::onLogout);
    }

    public static boolean inGrace(ServerPlayer player) {
        Long arrived = ARRIVALS.get(player.getUUID());
        if (arrived == null) {
            return false;
        }
        if (player.serverLevel().getGameTime() - arrived < GRACE_TICKS) {
            return true;
        }
        ARRIVALS.remove(player.getUUID());
        return false;
    }

    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (CYBERSPACE_NAMESPACE.equals(event.getTo().location().getNamespace())) {
            ARRIVALS.put(player.getUUID(), player.serverLevel().getGameTime());
        } else {
            ARRIVALS.remove(player.getUUID());
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ARRIVALS.remove(event.getEntity().getUUID());
    }
}
