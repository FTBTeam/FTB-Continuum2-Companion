package dev.ftb.mods.ftbcontinuum2companion.compat;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

public final class EraChecks {
    public static final String UNANCHORED = "unanchored";
    public static final String BLOCKED_KEY = "continuum2.era_gate.blocked";

    private EraChecks() {}

    @Nullable
    public static String eraOf(@Nullable Level level) {
        return level == null ? null : TimeVaultEras.eraFor(level).map(Era::id).orElse(null);
    }

    @Nullable
    public static String eraOf(@Nullable MinecraftServer server, @Nullable ResourceKey<Level> dimension) {
        if (dimension == null) {
            return null;
        }
        if (server != null) {
            Level target = server.getLevel(dimension);
            if (target != null) {
                return eraOf(target);
            }
        }
        return TimeVaultEras.eraFor(dimension.location(), null).map(Era::id).orElse(null);
    }

    public static String eraOrUnanchored(@Nullable Level level) {
        String era = eraOf(level);
        return era != null ? era : UNANCHORED;
    }

    public static boolean crossesEras(@Nullable Level from, @Nullable ResourceKey<Level> to) {
        if (from == null || to == null || TimeVaultEras.all().isEmpty()) {
            return false;
        }
        if (from.dimension().equals(to)) {
            return false;
        }
        return !Objects.equals(eraOf(from), eraOf(from.getServer(), to));
    }

    public static boolean gateBlocked(boolean gate, @Nullable Level from, @Nullable ResourceKey<Level> to) {
        return gate && crossesEras(from, to);
    }

    public static boolean gateBlocked(boolean gate, @Nullable Level from, @Nullable Level to) {
        return gate && to != null && crossesEras(from, to.dimension());
    }

    public static boolean wirelessEnergyAllowed(@Nullable Level from, @Nullable ResourceKey<Level> to) {
        if (from == null || to == null || TimeVaultEras.all().isEmpty()) {
            return true;
        }
        if (!crossesEras(from, to)) {
            return true;
        }
        int floor = wirelessFloor();
        return atOrAfter(eraOf(from), floor) && atOrAfter(eraOf(from.getServer(), to), floor);
    }

    public static boolean wirelessEnergyEraAllowed(@Nullable Level level) {
        if (level == null || TimeVaultEras.all().isEmpty()) {
            return true;
        }
        return atOrAfter(eraOf(level), wirelessFloor());
    }

    private static int wirelessFloor() {
        return TimeVaultEras.byId(CompanionConfig.wirelessEnergyMinEra())
                .map(Era::order)
                .orElse(Integer.MAX_VALUE);
    }

    private static boolean atOrAfter(@Nullable String eraId, int floor) {
        return TimeVaultEras.byId(eraId).map(era -> era.order() >= floor).orElse(false);
    }
}
