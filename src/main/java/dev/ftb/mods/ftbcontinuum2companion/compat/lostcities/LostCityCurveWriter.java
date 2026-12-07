package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import com.mojang.logging.LogUtils;
import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import com.simibubi.create.content.trains.track.TrackPropagator;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailSites.Curve;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailSites.End;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailSites.Inspection;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailSites.Site;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailSites.State;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

public final class LostCityCurveWriter {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_EXAMINED_PER_TICK = 256;
    private static final int MAX_WRITTEN_PER_TICK = 2;
    private static final long MAX_NANOS_PER_TICK = 4_000_000L;
    private static final int CLEARANCE = 3;
    private static final double HALF_WIDTH = 1.5;
    private static final double BED_WIDTH = 0.9;
    private static final int SAMPLES = 64;
    private static final String MATERIAL = "create:andesite";
    private static final int[][] REACH = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final Map<ResourceKey<Level>, LongLinkedOpenHashSet> QUEUE = new HashMap<>();
    private static final Map<ResourceKey<Level>, Long2ObjectMap<LongSet>> WAITING = new HashMap<>();

    public record Result(int curves, int skipped, int removed, int carved) {}

    private LostCityCurveWriter() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(LostCityCurveWriter::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(LostCityCurveWriter::onServerTick);
        NeoForge.EVENT_BUS.addListener(LostCityCurveWriter::onServerStopped);
    }

    public static int queued(ServerLevel level) {
        synchronized (QUEUE) {
            LongLinkedOpenHashSet queue = QUEUE.get(level.dimension());
            return queue == null ? 0 : queue.size();
        }
    }

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) {
            synchronized (QUEUE) {
                QUEUE.computeIfAbsent(level.dimension(), k -> new LongLinkedOpenHashSet())
                        .add(chunk.getPos().toLong());
            }
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        synchronized (QUEUE) {
            QUEUE.clear();
        }
        WAITING.clear();
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        int examined = 0;
        int written = 0;
        long deadline = System.nanoTime() + MAX_NANOS_PER_TICK;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            LongLinkedOpenHashSet queue;
            synchronized (QUEUE) {
                queue = QUEUE.get(level.dimension());
            }
            if (queue == null) {
                continue;
            }
            if (!LostCityRails.isLostCityLevel(level)) {
                synchronized (QUEUE) {
                    QUEUE.remove(level.dimension());
                }
                continue;
            }
            LongSet tried = new LongOpenHashSet();
            while (examined < MAX_EXAMINED_PER_TICK
                    && written < MAX_WRITTEN_PER_TICK
                    && (examined == 0 || System.nanoTime() < deadline)) {
                long key;
                synchronized (QUEUE) {
                    if (queue.isEmpty()) {
                        break;
                    }
                    key = queue.removeFirstLong();
                }
                examined++;
                written += visit(level, key, tried);
            }
        }
    }

    private static int visit(ServerLevel level, long key, LongSet tried) {
        int cx = ChunkPos.getX(key);
        int cz = ChunkPos.getZ(key);
        if (level.getChunkSource().getChunkNow(cx, cz) == null) {
            return 0;
        }
        LostCityTrackLinks links = LostCityTrackLinks.get(level);
        int written = 0;
        Long2ObjectMap<LongSet> waiting = WAITING.get(level.dimension());
        LongSet woken = waiting == null ? null : waiting.remove(key);
        if (woken != null) {
            for (long site : woken) {
                written += attempt(level, links, site);
            }
        }
        if (LostCityRails.cell(level, cx, cz).isEmpty()) {
            return written;
        }
        for (int[] offset : REACH) {
            long site = ChunkPos.asLong(cx + offset[0], cz + offset[1]);
            if (tried.add(site)) {
                written += attempt(level, links, site);
            }
        }
        return written;
    }

    private static int attempt(ServerLevel level, LostCityTrackLinks links, long site) {
        if (links.isWritten(site)) {
            return 0;
        }
        Optional<Site> planned = LostCityRailSites.plan(level, ChunkPos.getX(site), ChunkPos.getZ(site));
        if (planned.isEmpty()) {
            return 0;
        }
        OptionalLong missing = missingChunk(level, planned.get());
        if (missing.isPresent()) {
            WAITING.computeIfAbsent(level.dimension(), k -> new Long2ObjectOpenHashMap<>())
                    .computeIfAbsent(missing.getAsLong(), k -> new LongOpenHashSet())
                    .add(site);
            return 0;
        }
        write(level, planned.get());
        links.markWritten(site);
        return 1;
    }

    private static OptionalLong missingChunk(ServerLevel level, Site site) {
        for (Curve curve : site.curves()) {
            for (long chunk : curve.chunks()) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        int x = ChunkPos.getX(chunk) + dx;
                        int z = ChunkPos.getZ(chunk) + dz;
                        if (level.getChunkSource().getChunkNow(x, z) == null) {
                            return OptionalLong.of(ChunkPos.asLong(x, z));
                        }
                    }
                }
            }
        }
        return OptionalLong.empty();
    }

    public static Result write(ServerLevel level, Site site) {
        int curves = 0;
        int skipped = 0;
        int removed = 0;
        int carved = 0;
        List<BlockPos> anchors = new ArrayList<>();
        for (Curve curve : site.curves()) {
            Inspection inspection = LostCityRailSites.inspect(level, curve);
            if (inspection.state() != State.READY) {
                if (inspection.state() == State.MISMATCH) {
                    LOGGER.debug(
                            "Lost City rail curve {} at chunk {},{} left alone: {}",
                            curve.label(),
                            site.cell().chunkX(),
                            site.cell().chunkZ(),
                            inspection.detail());
                }
                skipped++;
                continue;
            }
            BezierConnection primary = new BezierConnection(
                    connection(curve.first(), curve.second(), true),
                    curve.first().anchor());
            for (BlockPos pos : curve.removed()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            removed += curve.removed().size();
            carved += carve(level, primary, flat(curve));
            anchor(level, curve.first().anchor(), primary);
            anchor(level, curve.second().anchor(), primary.secondary());
            anchors.add(curve.first().anchor());
            anchors.add(curve.second().anchor());
            curves++;
        }
        for (BlockPos pos : anchors) {
            BlockState state = level.getBlockState(pos);
            if (state.is(LostCityRailSites.TRACKS)) {
                TrackPropagator.onRailAdded(level, pos, state);
            }
        }
        return new Result(curves, skipped, removed, carved);
    }

    public static boolean connected(ServerLevel level, Curve curve) {
        return level.getBlockEntity(curve.first().anchor()) instanceof TrackBlockEntity track
                && track.getConnections().containsKey(curve.second().anchor());
    }

    private static void anchor(ServerLevel level, BlockPos pos, BezierConnection connection) {
        BlockState state = level.getBlockState(pos);
        if (!state.hasProperty(TrackBlock.HAS_BE)) {
            return;
        }
        if (!state.getValue(TrackBlock.HAS_BE)) {
            level.setBlock(pos, state.setValue(TrackBlock.HAS_BE, true), Block.UPDATE_ALL);
        }
        if (level.getBlockEntity(pos) instanceof TrackBlockEntity track) {
            track.addConnection(connection);
        }
    }

    private static boolean flat(Curve curve) {
        return curve.first().anchor().getY() == curve.second().anchor().getY()
                && curve.first().normal().equals(curve.second().normal())
                && curve.first().axis().y == 0
                && curve.second().axis().y == 0;
    }

    private static int carve(ServerLevel level, BezierConnection curve, boolean bed) {
        Set<BlockPos> band = new LinkedHashSet<>();
        int reach = Mth.ceil(HALF_WIDTH);
        for (int i = 0; i <= SAMPLES; i++) {
            Vec3 at = curve.getPosition(i / (double) SAMPLES);
            int base = Mth.floor(at.y + 1.0E-3);
            int x0 = Mth.floor(at.x);
            int z0 = Mth.floor(at.z);
            for (int x = x0 - reach; x <= x0 + reach; x++) {
                for (int z = z0 - reach; z <= z0 + reach; z++) {
                    double dx = x + 0.5 - at.x;
                    double dz = z + 0.5 - at.z;
                    double distance = dx * dx + dz * dz;
                    if (bed && distance <= BED_WIDTH * BED_WIDTH) {
                        band.add(new BlockPos(x, base, z));
                    }
                    if (distance > HALF_WIDTH * HALF_WIDTH) {
                        continue;
                    }
                    for (int y = base + 1; y <= base + CLEARANCE; y++) {
                        band.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        int carved = 0;
        for (BlockPos pos : band) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()
                    || state.is(LostCityRailSites.TRACKS)
                    || state.is(BlockTags.RAILS)
                    || state.hasBlockEntity()
                    || !state.getFluidState().isEmpty()
                    || state.getDestroySpeed(level, pos) < 0) {
                continue;
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            carved++;
        }
        return carved;
    }

    private static CompoundTag connection(End own, End other, boolean primary) {
        BlockPos at = own.anchor();
        Vec3 corner = Vec3.atLowerCornerOf(at);
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Girder", false);
        tag.putBoolean("Primary", primary);
        ListTag positions = new ListTag();
        for (BlockPos pos : new BlockPos[] {own.anchor(), other.anchor()}) {
            CompoundTag entry = new CompoundTag();
            entry.put("Pos", NbtUtils.writeBlockPos(pos.subtract(at)));
            positions.add(entry);
        }
        tag.put("Positions", positions);
        tag.put("Starts", pair(own.start().subtract(corner), other.start().subtract(corner)));
        tag.put("Axes", pair(own.axis(), other.axis()));
        tag.put("Normals", pair(own.normal(), other.normal()));
        tag.putString("Material", MATERIAL);
        return tag;
    }

    private static ListTag pair(Vec3 first, Vec3 second) {
        ListTag list = new ListTag();
        list.add(vector(first));
        list.add(vector(second));
        return list;
    }

    private static CompoundTag vector(Vec3 v) {
        ListTag values = new ListTag();
        values.add(DoubleTag.valueOf(v.x));
        values.add(DoubleTag.valueOf(v.y));
        values.add(DoubleTag.valueOf(v.z));
        CompoundTag tag = new CompoundTag();
        tag.put("V", values);
        return tag;
    }
}
