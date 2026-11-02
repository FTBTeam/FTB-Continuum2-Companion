package dev.ftb.mods.ftbcontinuum2companion.augment;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.player.Player;

public final class AugmentCooldowns {
    private static final Map<UUID, Map<String, Long>> READY_AT = new ConcurrentHashMap<>();

    private AugmentCooldowns() {}

    public static boolean ready(Player player, String key) {
        Long until = READY_AT.getOrDefault(player.getUUID(), Map.of()).get(key);
        return until == null || player.level().getGameTime() >= until;
    }

    public static void start(Player player, String key, int ticks) {
        READY_AT.computeIfAbsent(player.getUUID(), id -> new HashMap<>())
                .put(key, player.level().getGameTime() + ticks);
    }

    public static boolean tryUse(Player player, String key, int ticks) {
        if (!ready(player, key)) {
            return false;
        }
        start(player, key, ticks);
        return true;
    }
}
