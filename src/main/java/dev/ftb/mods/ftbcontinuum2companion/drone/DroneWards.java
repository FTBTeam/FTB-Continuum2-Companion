package dev.ftb.mods.ftbcontinuum2companion.drone;

import dev.ftb.mods.ftbcontinuum2companion.incursion.SpawnWards;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;

// What stops a drone arriving also stops it choosing a target there: claims and anything that blocks monster spawns
public final class DroneWards {
    private static final int TTL_TICKS = 100;
    private static final int MAX_ENTRIES = 8192;
    private static final Map<GlobalPos, Entry> CACHE = new HashMap<>();

    private record Entry(boolean warded, long expires) {}

    private DroneWards() {}

    public static boolean protectedAt(ServerLevel level, BlockPos pos) {
        return DroneClaims.claimed(level, pos) || warded(level, pos);
    }

    private static boolean warded(ServerLevel level, BlockPos pos) {
        long now = level.getGameTime();
        GlobalPos key = GlobalPos.of(level.dimension(), pos.immutable());
        Entry entry = CACHE.get(key);
        if (entry != null && entry.expires() > now) {
            return entry.warded();
        }
        if (CACHE.size() >= MAX_ENTRIES) {
            CACHE.values().removeIf(e -> e.expires() <= now);
            if (CACHE.size() >= MAX_ENTRIES) {
                CACHE.clear();
            }
        }
        boolean warded = SpawnWards.warded(level, pos);
        CACHE.put(key, new Entry(warded, now + TTL_TICKS));
        return warded;
    }
}
