package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LostCityRails {
    private static final Logger LOGGER = LoggerFactory.getLogger(LostCityRails.class);
    private static final AtomicBoolean REPORTED = new AtomicBoolean();

    public enum Kind {
        HORIZONTAL('-'),
        VERTICAL('|'),
        THREE_SPLIT('3'),
        DOUBLE_BEND('B'),
        STATION_SURFACE('S'),
        STATION_UNDERGROUND('U'),
        STATION_EXTENSION_SURFACE('s'),
        STATION_EXTENSION_UNDERGROUND('u'),
        GOING_DOWN_TWO_FROM_SURFACE('2'),
        GOING_DOWN_ONE_FROM_SURFACE('1'),
        GOING_DOWN_FURTHER('d'),
        RAILS_END_HERE('X'),
        UNKNOWN('?');

        private final char symbol;

        Kind(char symbol) {
            this.symbol = symbol;
        }

        public char symbol() {
            return symbol;
        }

        public boolean isStation() {
            return this == STATION_SURFACE
                    || this == STATION_UNDERGROUND
                    || this == STATION_EXTENSION_SURFACE
                    || this == STATION_EXTENSION_UNDERGROUND;
        }

        public boolean isTurn() {
            return this == THREE_SPLIT || this == DOUBLE_BEND;
        }

        static Kind of(String name) {
            for (Kind kind : values()) {
                if (kind.name().equals(name)) {
                    return kind;
                }
            }
            return UNKNOWN;
        }
    }

    public enum Direction {
        BI,
        WEST,
        EAST,
        UNKNOWN;

        static Direction of(String name) {
            for (Direction direction : values()) {
                if (direction.name().equals(name)) {
                    return direction;
                }
            }
            return UNKNOWN;
        }
    }

    public record RailCell(int chunkX, int chunkZ, Kind kind, int level, int y, Direction direction, int rails) {
        public int[] trackRows() {
            return switch (LostCityTunnels.trackCount(rails)) {
                case 0 -> new int[] {5, 7, 9};
                case 1 -> new int[] {7};
                default -> new int[] {5, 9};
            };
        }

        public boolean mirrored() {
            return direction == Direction.EAST;
        }

        public int trackY() {
            return y + 1;
        }
    }

    private record Reflection(
            Object api,
            Method getLostInfo,
            Method getChunkInfo,
            Method getRailType,
            Method getRailLevel,
            Method getRealHeight,
            @Nullable Method getRailInfo,
            @Nullable Method getDirection,
            @Nullable Method getRails) {}

    private static volatile boolean resolved;
    private static volatile Reflection reflection;

    private LostCityRails() {}

    public static String closedSides(Level level, RailCell cell) {
        boolean split = cell.kind() == Kind.THREE_SPLIT;
        if (!split && cell.kind() != Kind.DOUBLE_BEND) {
            return "";
        }
        int east = cell.mirrored() ? -1 : 1;
        int x = cell.chunkX();
        int z = cell.chunkZ();
        StringBuilder closed = new StringBuilder();
        if (cell(level, x, z - 1).isEmpty()) {
            closed.append('n');
        }
        if (cell(level, x, z + 1).isEmpty()) {
            closed.append('s');
        }
        if (split && cell(level, x + east, z).isEmpty()) {
            closed.append('e');
        }
        if (cell(level, x - east, z).isEmpty()) {
            closed.append('w');
        }
        return closed.toString();
    }

    public static boolean available() {
        return resolve() != null;
    }

    public static boolean isLostCityLevel(Level level) {
        return info(level) != null;
    }

    public static Optional<RailCell> cell(Level level, int chunkX, int chunkZ) {
        Reflection r = resolve();
        if (r == null) {
            return Optional.empty();
        }
        Object info = info(level);
        if (info == null) {
            return Optional.empty();
        }
        try {
            Object chunk = r.getChunkInfo().invoke(info, chunkX, chunkZ);
            if (chunk == null) {
                return Optional.empty();
            }
            Object type = r.getRailType().invoke(chunk);
            String name = type == null ? "NONE" : ((Enum<?>) type).name();
            if (name.equals("NONE")) {
                return Optional.empty();
            }
            int railLevel = (int) r.getRailLevel().invoke(chunk);
            int y = (int) r.getRealHeight().invoke(info, railLevel);
            return Optional.of(
                    new RailCell(chunkX, chunkZ, Kind.of(name), railLevel, y, direction(r, chunk), rails(r, chunk)));
        } catch (ReflectiveOperationException | RuntimeException e) {
            report(e);
            return Optional.empty();
        }
    }

    private static int rails(Reflection r, Object chunk) throws ReflectiveOperationException {
        if (r.getRailInfo() == null
                || r.getRails() == null
                || !r.getRailInfo().getDeclaringClass().isInstance(chunk)) {
            return 0;
        }
        Object railInfo = r.getRailInfo().invoke(chunk);
        return railInfo == null ? 0 : (int) r.getRails().invoke(railInfo);
    }

    private static Direction direction(Reflection r, Object chunk) throws ReflectiveOperationException {
        if (r.getRailInfo() == null
                || r.getDirection() == null
                || !r.getRailInfo().getDeclaringClass().isInstance(chunk)) {
            return Direction.UNKNOWN;
        }
        Object railInfo = r.getRailInfo().invoke(chunk);
        if (railInfo == null) {
            return Direction.UNKNOWN;
        }
        Object direction = r.getDirection().invoke(railInfo);
        return direction == null ? Direction.UNKNOWN : Direction.of(((Enum<?>) direction).name());
    }

    @Nullable
    private static Object info(Level level) {
        Reflection r = resolve();
        if (r == null) {
            return null;
        }
        try {
            return r.getLostInfo().invoke(r.api(), level);
        } catch (ReflectiveOperationException | RuntimeException e) {
            report(e);
            return null;
        }
    }

    @Nullable
    private static Reflection resolve() {
        if (resolved) {
            return reflection;
        }
        synchronized (LostCityRails.class) {
            if (resolved) {
                return reflection;
            }
            reflection = load();
            resolved = true;
            return reflection;
        }
    }

    @Nullable
    private static Reflection load() {
        if (!ModList.get().isLoaded("lostcities")) {
            return null;
        }
        try {
            Class<?> main = Class.forName("mcjty.lostcities.LostCities");
            Object api = main.getField("lostCitiesImp").get(null);
            Class<?> apiType = Class.forName("mcjty.lostcities.api.ILostCities");
            Class<?> infoType = Class.forName("mcjty.lostcities.api.ILostCityInformation");
            Class<?> chunkType = Class.forName("mcjty.lostcities.api.ILostChunkInfo");
            Method getRailInfo = null;
            Method getDirection = null;
            Method getRails = null;
            try {
                getRailInfo = Class.forName("mcjty.lostcities.worldgen.lost.BuildingInfo")
                        .getMethod("getRailInfo");
                getDirection = getRailInfo.getReturnType().getMethod("getDirection");
                getRails = getRailInfo.getReturnType().getMethod("getRails");
            } catch (ReflectiveOperationException | RuntimeException e) {
                LOGGER.warn("Could not read the Lost Cities rail direction: {}", e.toString());
                getRailInfo = null;
                getDirection = null;
                getRails = null;
            }
            return new Reflection(
                    api,
                    apiType.getMethod("getLostInfo", Level.class),
                    infoType.getMethod("getChunkInfo", int.class, int.class),
                    chunkType.getMethod("getRailType"),
                    chunkType.getMethod("getRailLevel"),
                    infoType.getMethod("getRealHeight", int.class),
                    getRailInfo,
                    getDirection,
                    getRails);
        } catch (ReflectiveOperationException | RuntimeException e) {
            report(e);
            return null;
        }
    }

    private static void report(Exception e) {
        if (REPORTED.compareAndSet(false, true)) {
            LOGGER.warn("Could not read the Lost Cities rail layout: {}", e.toString());
        }
    }
}
