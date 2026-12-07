package dev.ftb.mods.ftbcontinuum2companion.drone.machine;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

public final class MachineLeases {
    public static final int LAPSE_TICKS = 20;

    private static final Map<ResourceKey<Level>, Map<Long, Lease>> LEASES = new HashMap<>();
    private static int count;

    private MachineLeases() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(MachineLeases::onLevelTick);
        NeoForge.EVENT_BUS.addListener(MachineLeases::onStopped);
    }

    public enum Kind {
        SPEED,
        EXTRA_OUTPUT,
        VOLTAGE,
        VIRUS,
        SKIP
    }

    private static final class Lease {
        double speed = 1.0;
        long speedUntil;
        double extraChance;
        long extraUntil;
        long voltageUntil;
        double virusSpeed = 1.0;
        long virusUntil;
        double skipChance;
        long skipUntil;
    }

    public static void renew(Level level, BlockPos pos, Kind kind, double value) {
        renew(level, pos, kind, value, LAPSE_TICKS);
    }

    public static void renew(Level level, BlockPos pos, Kind kind, double value, int ticks) {
        Map<Long, Lease> byPos = LEASES.computeIfAbsent(level.dimension(), k -> new HashMap<>());
        Lease lease = byPos.get(pos.asLong());
        if (lease == null) {
            lease = new Lease();
            byPos.put(pos.asLong(), lease);
            count++;
        }
        long until = level.getGameTime() + ticks;
        switch (kind) {
            case SPEED -> {
                lease.speed = value;
                lease.speedUntil = until;
            }
            case EXTRA_OUTPUT -> {
                lease.extraChance = value;
                lease.extraUntil = until;
            }
            case VOLTAGE -> lease.voltageUntil = until;
            case VIRUS -> {
                lease.virusSpeed = value;
                lease.virusUntil = until;
            }
            case SKIP -> {
                lease.skipChance = value;
                lease.skipUntil = until;
            }
        }
    }

    public static void clear(Level level, BlockPos pos) {
        Map<Long, Lease> byPos = LEASES.get(level.dimension());
        if (byPos != null && byPos.remove(pos.asLong()) != null) {
            count--;
        }
    }

    public static double speed(Object behavior) {
        Lease lease = lease(behavior);
        if (lease == null || !(behavior instanceof BlockEntity be) || be.getLevel() == null) {
            return 1.0;
        }
        long now = be.getLevel().getGameTime();
        double speed = now <= lease.speedUntil ? lease.speed : 1.0;
        return now <= lease.virusUntil ? speed * lease.virusSpeed : speed;
    }

    public static double extraChance(Object behavior) {
        Lease lease = lease(behavior);
        if (lease == null || !(behavior instanceof BlockEntity be) || be.getLevel() == null) {
            return 0.0;
        }
        return be.getLevel().getGameTime() <= lease.extraUntil ? lease.extraChance : 0.0;
    }

    public static boolean skipTick(BlockEntity be) {
        Lease lease = lease(be);
        if (lease == null) {
            return false;
        }
        Level level = be.getLevel();
        return level.getGameTime() <= lease.skipUntil && level.random.nextDouble() < lease.skipChance;
    }

    public static boolean voltage(Object behavior) {
        Lease lease = lease(behavior);
        return lease != null
                && behavior instanceof BlockEntity be
                && be.getLevel() != null
                && be.getLevel().getGameTime() <= lease.voltageUntil;
    }

    private static Lease lease(Object behavior) {
        if (count == 0 || !(behavior instanceof BlockEntity be) || be.getLevel() == null) {
            return null;
        }
        Map<Long, Lease> byPos = LEASES.get(be.getLevel().dimension());
        return byPos == null ? null : byPos.get(be.getBlockPos().asLong());
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (count == 0 || event.getLevel().isClientSide() || event.getLevel().getGameTime() % 20 != 0) {
            return;
        }
        Map<Long, Lease> byPos = LEASES.get(event.getLevel().dimension());
        if (byPos == null) {
            return;
        }
        long now = event.getLevel().getGameTime();
        Iterator<Lease> it = byPos.values().iterator();
        while (it.hasNext()) {
            Lease lease = it.next();
            if (now > lease.speedUntil
                    && now > lease.extraUntil
                    && now > lease.voltageUntil
                    && now > lease.virusUntil
                    && now > lease.skipUntil) {
                it.remove();
                count--;
            }
        }
    }

    private static void onStopped(ServerStoppedEvent event) {
        LEASES.clear();
        count = 0;
    }
}
