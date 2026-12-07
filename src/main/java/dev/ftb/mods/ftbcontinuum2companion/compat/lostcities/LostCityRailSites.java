package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRails.Direction;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRails.Kind;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRails.RailCell;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

public final class LostCityRailSites {
    public static final TagKey<Block> TRACKS =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("create", "tracks"));

    private static final int NORTH_ROW = 5;
    private static final int SOUTH_ROW = 9;
    private static final int TURN_REACH = 8;
    private static final int MIN_TURN_REACH = 4;
    private static final int CROSSOVER_INSET = 1;
    private static final double S = Math.sqrt(0.5);
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final String FLAT_X = "xo";
    private static final String FLAT_Z = "zo";

    public record End(BlockPos anchor, String shape, Vec3 start, Vec3 axis, Vec3 normal) {}

    public record Curve(String label, End first, End second, List<BlockPos> removed) {
        public Stream<BlockPos> blocks() {
            return Stream.concat(Stream.of(first.anchor(), second.anchor()), removed.stream());
        }

        public LongSet chunks() {
            LongSet chunks = new LongLinkedOpenHashSet();
            blocks().forEach(pos -> chunks.add(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4)));
            return chunks;
        }
    }

    public record Site(RailCell cell, List<Curve> curves, List<String> skipped) {}

    public enum State {
        READY,
        WRITTEN,
        UNLOADED,
        MISMATCH
    }

    public record Inspection(State state, String detail) {}

    private LostCityRailSites() {}

    public static Optional<Site> plan(Level level, int chunkX, int chunkZ) {
        Optional<RailCell> found = LostCityRails.cell(level, chunkX, chunkZ);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        RailCell cell = found.get();
        return switch (cell.kind()) {
            case DOUBLE_BEND -> Optional.of(turns(level, cell, -1));
            case THREE_SPLIT -> Optional.of(turns(level, cell, 1));
            case HORIZONTAL -> crossover(level, cell);
            default -> ramp(cell);
        };
    }

    private static Optional<Site> ramp(RailCell cell) {
        return switch (cell.kind()) {
            case GOING_DOWN_FURTHER, GOING_DOWN_TWO_FROM_SURFACE -> Optional.of(ramp(cell, 1, 12));
            case GOING_DOWN_ONE_FROM_SURFACE -> Optional.of(ramp(cell, 0, 6));
            default -> Optional.empty();
        };
    }

    private static Site ramp(RailCell cell, int footLocal, int rise) {
        if (cell.direction() == Direction.UNKNOWN) {
            return new Site(cell, List.of(), List.of("rail direction unknown"));
        }
        boolean mirrored = cell.mirrored();
        int u = mirrored ? -1 : 1;
        int baseX = cell.chunkX() << 4;
        int foot = baseX + (mirrored ? 15 - footLocal : footLocal);
        int top = baseX + (mirrored ? 15 - (footLocal + rise) : footLocal + rise);
        int y0 = cell.trackY();
        int y1 = y0 + rise;
        String slope = mirrored ? "aw" : "ae";
        List<Curve> curves = new ArrayList<>();
        for (int row : cell.trackRows()) {
            int z = (cell.chunkZ() << 4) + row;
            double zc = z + 0.5;
            curves.add(new Curve(
                    "row " + row + " foot",
                    new End(
                            new BlockPos(foot - 2 * u, y0, z),
                            FLAT_X,
                            new Vec3(foot - 2 * u + 0.5 + 0.5 * u, y0, zc),
                            new Vec3(u, 0, 0),
                            UP),
                    new End(
                            new BlockPos(foot + u, y0 + 1, z),
                            slope,
                            new Vec3(foot + u + 0.5 - 0.5 * u, y0 + 1, zc),
                            new Vec3(-u * S, -S, 0),
                            new Vec3(-u * S, S, 0)),
                    List.of(new BlockPos(foot - u, y0, z), new BlockPos(foot, y0, z))));
            curves.add(new Curve(
                    "row " + row + " top",
                    new End(
                            new BlockPos(top - 2 * u, y1 - 2, z),
                            slope,
                            new Vec3(top - 2 * u + 0.5 + 0.5 * u, y1 - 1, zc),
                            new Vec3(u * S, S, 0),
                            new Vec3(-u * S, S, 0)),
                    new End(
                            new BlockPos(top + u, y1, z),
                            FLAT_X,
                            new Vec3(top + u + 0.5 - 0.5 * u, y1, zc),
                            new Vec3(-u, 0, 0),
                            UP),
                    List.of(new BlockPos(top - u, y1 - 1, z), new BlockPos(top, y1, z))));
        }
        return new Site(cell, curves, List.of());
    }

    private static Site turns(Level level, RailCell cell, int side) {
        if (cell.direction() == Direction.UNKNOWN) {
            return new Site(cell, List.of(), List.of("rail direction unknown"));
        }
        boolean mirrored = cell.mirrored();
        boolean split = cell.kind() == Kind.THREE_SPLIT;
        int s = mirrored ? -side : side;
        int column = (cell.chunkX() << 4) + (mirrored ? 7 : 8);
        int y = cell.trackY();
        List<Curve> curves = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        Optional<RailCell> beside = LostCityRails.cell(level, cell.chunkX() + s, cell.chunkZ());
        Optional<Site> besideRamp = beside.flatMap(LostCityRailSites::ramp);
        Optional<String> across = split && besideRamp.isEmpty()
                ? neighbourProblem(level, cell, cell.chunkX() + s, cell.chunkZ(), false)
                : Optional.empty();
        int[] arms = split ? new int[] {s, -s} : new int[] {s};
        for (int row : new int[] {NORTH_ROW, SOUTH_ROW}) {
            int v = row == NORTH_ROW ? -1 : 1;
            Optional<String> vertical = neighbourProblem(level, cell, cell.chunkX(), cell.chunkZ() + v, true);
            for (int d : arms) {
                String label = (v < 0 ? "north" : "south") + " turn " + (d > 0 ? "east" : "west");
                boolean outside = split && d == s;
                Optional<String> problem = vertical.or(() -> outside ? across : missingBeside(level, cell, d));
                if (problem.isPresent()) {
                    skipped.add(label + ": " + problem.get());
                    continue;
                }
                int z = (cell.chunkZ() << 4) + row;
                int reach = outside
                        ? besideRamp
                                .map(site -> sharedReach(site, column, y, z))
                                .orElse(TURN_REACH)
                        : TURN_REACH;
                if (reach < MIN_TURN_REACH) {
                    skipped.add(label + ": the ramp beside it leaves " + reach + " block(s) for the turn");
                    continue;
                }
                int xa = column + d * reach;
                int zb = z + v * reach;
                curves.add(new Curve(
                        label,
                        new End(
                                new BlockPos(xa, y, z),
                                FLAT_X,
                                new Vec3(xa + 0.5 - 0.5 * d, y, z + 0.5),
                                new Vec3(-d, 0, 0),
                                UP),
                        new End(
                                new BlockPos(column, y, zb),
                                FLAT_Z,
                                new Vec3(column + 0.5, y, zb + 0.5 - 0.5 * v),
                                new Vec3(0, 0, -v),
                                UP),
                        List.of()));
            }
        }
        return new Site(cell, curves, skipped);
    }

    private static Optional<Site> crossover(Level level, RailCell cell) {
        if (cell.trackRows().length != 2) {
            return Optional.empty();
        }
        for (int e : new int[] {1, -1}) {
            Optional<RailCell> found = LostCityRails.cell(level, cell.chunkX() + e, cell.chunkZ());
            if (found.isEmpty()) {
                continue;
            }
            RailCell junction = found.get();
            if (junction.y() != cell.y() || junction.direction() == Direction.UNKNOWN) {
                continue;
            }
            boolean fits =
                    switch (junction.kind()) {
                        case THREE_SPLIT -> true;
                        case DOUBLE_BEND -> e == (junction.mirrored() ? -1 : 1);
                        default -> false;
                    };
            if (fits) {
                return Optional.of(new Site(cell, List.of(crossover(cell, e)), List.of()));
            }
        }
        return Optional.empty();
    }

    private static Curve crossover(RailCell cell, int e) {
        int baseX = cell.chunkX() << 4;
        int y = cell.trackY();
        int near = baseX + (e > 0 ? 15 - CROSSOVER_INSET : CROSSOVER_INSET);
        int far = baseX + (e > 0 ? CROSSOVER_INSET : 15 - CROSSOVER_INSET);
        int nearZ = (cell.chunkZ() << 4) + SOUTH_ROW;
        int farZ = (cell.chunkZ() << 4) + NORTH_ROW;
        return new Curve(
                "crossover " + (e > 0 ? "east" : "west"),
                new End(
                        new BlockPos(near, y, nearZ),
                        FLAT_X,
                        new Vec3(near + 0.5 - 0.5 * e, y, nearZ + 0.5),
                        new Vec3(-e, 0, 0),
                        UP),
                new End(
                        new BlockPos(far, y, farZ),
                        FLAT_X,
                        new Vec3(far + 0.5 + 0.5 * e, y, farZ + 0.5),
                        new Vec3(e, 0, 0),
                        UP),
                List.of());
    }

    private static int sharedReach(Site ramp, int column, int y, int z) {
        int reach = TURN_REACH;
        for (Curve curve : ramp.curves()) {
            for (End end : new End[] {curve.first(), curve.second()}) {
                BlockPos anchor = end.anchor();
                if (FLAT_X.equals(end.shape()) && anchor.getZ() == z && anchor.getY() == y) {
                    reach = Math.min(reach, Math.abs(anchor.getX() - column));
                }
            }
        }
        return reach;
    }

    private static Optional<String> missingBeside(Level level, RailCell cell, int side) {
        int x = cell.chunkX() + side;
        return LostCityRails.cell(level, x, cell.chunkZ()).isPresent()
                ? Optional.empty()
                : Optional.of("no rail in chunk " + x + "," + cell.chunkZ() + ", the hall is closed there");
    }

    private static Optional<String> neighbourProblem(
            Level level, RailCell cell, int chunkX, int chunkZ, boolean vertical) {
        Optional<RailCell> found = LostCityRails.cell(level, chunkX, chunkZ);
        if (found.isEmpty()) {
            return Optional.of("no rail in chunk " + chunkX + "," + chunkZ);
        }
        RailCell other = found.get();
        if (vertical && other.kind() != Kind.VERTICAL) {
            return Optional.of("chunk " + chunkX + "," + chunkZ + " is " + other.kind() + ", not VERTICAL");
        }
        if (!vertical && other.kind() != Kind.HORIZONTAL && !other.kind().isStation()) {
            return Optional.of("chunk " + chunkX + "," + chunkZ + " is " + other.kind());
        }
        if (other.y() != cell.y()) {
            return Optional.of("chunk " + chunkX + "," + chunkZ + " is at y " + other.y() + ", not " + cell.y());
        }
        if (vertical && other.mirrored() != cell.mirrored()) {
            return Optional.of("chunk " + chunkX + "," + chunkZ + " carries its track on the other column");
        }
        return Optional.empty();
    }

    public static Inspection inspect(ServerLevel level, Curve curve) {
        List<BlockPos> blocks = curve.blocks().toList();
        List<BlockState> states = new ArrayList<>(blocks.size());
        for (BlockPos pos : blocks) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) {
                return new Inspection(State.UNLOADED, "chunk " + (pos.getX() >> 4) + "," + (pos.getZ() >> 4));
            }
            states.add(chunk.getBlockState(pos));
        }
        End[] ends = {curve.first(), curve.second()};
        for (int i = 0; i < ends.length; i++) {
            BlockState state = states.get(i);
            if (!state.is(TRACKS)) {
                return new Inspection(State.MISMATCH, "anchor " + shortPos(ends[i].anchor()) + " is not track");
            }
            String shape = property(state, "shape");
            if (!ends[i].shape().equals(shape)) {
                return new Inspection(
                        State.MISMATCH,
                        "anchor " + shortPos(ends[i].anchor()) + " is " + shape + ", not " + ends[i].shape());
            }
        }
        if (ModList.get().isLoaded("create") && LostCityCurveWriter.connected(level, curve)) {
            return new Inspection(State.WRITTEN, "");
        }
        int rails = 0;
        BlockPos firstGap = null;
        for (int i = ends.length; i < blocks.size(); i++) {
            BlockState state = states.get(i);
            if (state.is(TRACKS) || state.is(BlockTags.RAILS)) {
                rails++;
            } else if (firstGap == null) {
                firstGap = blocks.get(i);
            }
        }
        int removed = blocks.size() - ends.length;
        if (rails == removed) {
            return new Inspection(State.READY, "");
        }
        return new Inspection(
                State.MISMATCH,
                (removed - rails) + " of " + removed + " blocks to replace are not track, first " + shortPos(firstGap));
    }

    private static String property(BlockState state, String name) {
        Property<?> property = state.getBlock().getStateDefinition().getProperty(name);
        return property == null ? "" : valueName(state, property);
    }

    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    public static String shortPos(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }
}
