package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackGraphHelper;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.track.ITrackBlock;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackPropagator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class LostCityTrackLinker {
    private static final int MARGIN = 2;
    private static final int MAX_EXAMINED_PER_TICK = 256;
    private static final int MAX_LINKED_PER_TICK = 4;
    private static final long MAX_NANOS_PER_TICK = 3_000_000L;
    private static final double NODE_REACH_SQR = 2.25;
    private static final Map<ResourceKey<Level>, LongLinkedOpenHashSet> QUEUE = new HashMap<>();

    private LostCityTrackLinker() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(LostCityTrackLinker::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(LostCityTrackLinker::onServerTick);
        NeoForge.EVENT_BUS.addListener(LostCityTrackLinker::onServerStopped);
    }

    public static boolean stopsAt(BlockGetter reader, TrackNodeLocation location) {
        if (!(reader instanceof ServerLevel readerLevel)) {
            return false;
        }
        ServerLevel level = location.dimension == null
                ? readerLevel
                : readerLevel.getServer().getLevel(location.dimension);
        if (level == null) {
            return false;
        }
        ServerChunkCache cache = level.getChunkSource();
        LongSet unloaded = null;
        for (BlockPos pos : location.allAdjacent()) {
            for (int dx = -MARGIN; dx <= MARGIN; dx += 2 * MARGIN) {
                for (int dz = -MARGIN; dz <= MARGIN; dz += 2 * MARGIN) {
                    int cx = SectionPos.blockToSectionCoord(pos.getX() + dx);
                    int cz = SectionPos.blockToSectionCoord(pos.getZ() + dz);
                    if (cache.getChunkNow(cx, cz) == null) {
                        if (unloaded == null) {
                            unloaded = new LongOpenHashSet();
                        }
                        unloaded.add(ChunkPos.asLong(cx, cz));
                    }
                }
            }
        }
        if (unloaded == null || !LostCityRails.isLostCityLevel(level)) {
            return false;
        }
        LostCityTrackLinks links = LostCityTrackLinks.get(level);
        boolean waitsOnGround = false;
        for (long chunk : unloaded) {
            if (LostCityRails.cell(level, ChunkPos.getX(chunk), ChunkPos.getZ(chunk))
                    .isPresent()) {
                links.addPending(chunk);
            } else {
                waitsOnGround = true;
            }
        }
        if (waitsOnGround) {
            BlockPos anchor = location.allAdjacent().iterator().next();
            links.addPending(ChunkPos.asLong(
                    SectionPos.blockToSectionCoord(anchor.getX()), SectionPos.blockToSectionCoord(anchor.getZ())));
        }
        return true;
    }

    private static void wakePendingNeighbours(ServerLevel level, int cx, int cz) {
        LostCityTrackLinks links = LostCityTrackLinks.get(level);
        if (links.pendingCount() == 0) {
            return;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long key = ChunkPos.asLong(cx + dx, cz + dz);
                if ((dx != 0 || dz != 0)
                        && links.isPending(key)
                        && level.getChunkSource().getChunkNow(cx + dx, cz + dz) != null) {
                    synchronized (QUEUE) {
                        QUEUE.computeIfAbsent(level.dimension(), k -> new LongLinkedOpenHashSet())
                                .add(key);
                    }
                }
            }
        }
    }

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) {
            long key = chunk.getPos().toLong();
            synchronized (QUEUE) {
                QUEUE.computeIfAbsent(level.dimension(), k -> new LongLinkedOpenHashSet())
                        .add(key);
            }
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        synchronized (QUEUE) {
            QUEUE.clear();
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        int examined = 0;
        int linked = 0;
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
            while (examined < MAX_EXAMINED_PER_TICK
                    && linked < MAX_LINKED_PER_TICK
                    && (examined == 0 || System.nanoTime() < deadline)) {
                long key;
                synchronized (QUEUE) {
                    if (queue.isEmpty()) {
                        break;
                    }
                    key = queue.removeFirstLong();
                }
                examined++;
                if (link(level, key)) {
                    linked++;
                }
            }
        }
    }

    private static boolean link(ServerLevel level, long key) {
        int cx = ChunkPos.getX(key);
        int cz = ChunkPos.getZ(key);
        LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null) {
            return false;
        }
        if (LostCityRails.cell(level, cx, cz).isEmpty()) {
            wakePendingNeighbours(level, cx, cz);
            return false;
        }
        boolean pending = LostCityTrackLinks.get(level).takePending(key);
        List<BlockPos> tracks = findTracks(chunk);
        if (tracks.isEmpty()) {
            return false;
        }
        boolean ran = false;
        for (List<BlockPos> component : components(tracks)) {
            if (!pending && touchesNode(level, component)) {
                continue;
            }
            BlockPos start = safeStart(level, chunk, component);
            if (start == null) {
                if (pending) {
                    LostCityTrackLinks.get(level).addPending(key);
                }
                continue;
            }
            BlockState state = chunk.getBlockState(start);
            TrackPropagator.onRailAdded(level, start, state);
            ran = true;
        }
        return ran;
    }

    private static BlockPos safeStart(ServerLevel level, LevelChunk chunk, List<BlockPos> component) {
        ServerChunkCache cache = level.getChunkSource();
        for (BlockPos pos : component) {
            BlockState state = chunk.getBlockState(pos);
            if (state.hasProperty(TrackBlock.HAS_BE) && state.getValue(TrackBlock.HAS_BE)) {
                continue;
            }
            boolean loaded = true;
            for (int dx = -MARGIN; dx <= MARGIN && loaded; dx += 2 * MARGIN) {
                for (int dz = -MARGIN; dz <= MARGIN && loaded; dz += 2 * MARGIN) {
                    loaded = cache.getChunkNow(
                                    SectionPos.blockToSectionCoord(pos.getX() + dx),
                                    SectionPos.blockToSectionCoord(pos.getZ() + dz))
                            != null;
                }
            }
            if (loaded) {
                return pos;
            }
        }
        return null;
    }

    private static List<BlockPos> findTracks(LevelChunk chunk) {
        List<BlockPos> tracks = new ArrayList<>();
        LevelChunkSection[] sections = chunk.getSections();
        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(s -> s.getBlock() instanceof ITrackBlock)) {
                continue;
            }
            int baseY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (section.getBlockState(x, y, z).getBlock() instanceof ITrackBlock) {
                            tracks.add(new BlockPos(baseX + x, baseY + y, baseZ + z));
                        }
                    }
                }
            }
        }
        return tracks;
    }

    private static List<List<BlockPos>> components(List<BlockPos> tracks) {
        Set<BlockPos> left = new HashSet<>(tracks);
        List<List<BlockPos>> components = new ArrayList<>();
        for (BlockPos seed : tracks) {
            if (!left.remove(seed)) {
                continue;
            }
            List<BlockPos> component = new ArrayList<>();
            ArrayDeque<BlockPos> open = new ArrayDeque<>();
            open.add(seed);
            while (!open.isEmpty()) {
                BlockPos pos = open.poll();
                component.add(pos);
                for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                    if (left.remove(next)) {
                        open.add(next.immutable());
                    }
                }
            }
            components.add(component);
        }
        return components;
    }

    private static boolean touchesNode(ServerLevel level, List<BlockPos> component) {
        ResourceKey<Level> dimension = level.dimension();
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : component) {
            minX = Math.min(minX, pos.getX());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        for (TrackGraph graph : Create.RAILWAYS.trackNetworks.values()) {
            for (TrackNodeLocation node : graph.getNodes()) {
                if (!dimension.equals(node.dimension)) {
                    continue;
                }
                Vec3 at = node.getLocation();
                if (at.x < minX - 1 || at.x > maxX + 2 || at.z < minZ - 1 || at.z > maxZ + 2) {
                    continue;
                }
                for (BlockPos pos : component) {
                    if (pos.getBottomCenter().distanceToSqr(at) <= NODE_REACH_SQR) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static int describe(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        Vec3 here = source.getPosition();
        int graphs = 0;
        int nodes = 0;
        int junctions = 0;
        double best = Double.MAX_VALUE;
        int bestSize = 0;
        for (TrackGraph graph : Create.RAILWAYS.trackNetworks.values()) {
            int count = 0;
            double nearest = Double.MAX_VALUE;
            for (TrackNodeLocation node : graph.getNodes()) {
                if (level.dimension().equals(node.dimension)) {
                    count++;
                    TrackNode found = graph.locateNode(node);
                    if (found != null && graph.getConnectionsFrom(found).size() > 2) {
                        junctions++;
                    }
                    nearest = Math.min(nearest, node.getLocation().distanceToSqr(here));
                }
            }
            if (count > 0) {
                graphs++;
                nodes += count;
            }
            if (nearest < best) {
                best = nearest;
                bestSize = count;
            }
        }
        int queued;
        synchronized (QUEUE) {
            LongLinkedOpenHashSet queue = QUEUE.get(level.dimension());
            queued = queue == null ? 0 : queue.size();
        }
        int pending = LostCityTrackLinks.get(level).pendingCount();
        StringBuilder text = new StringBuilder();
        text.append("Track graphs in ")
                .append(level.dimension().location())
                .append(": ")
                .append(graphs)
                .append(" with ")
                .append(nodes)
                .append(" nodes, ")
                .append(junctions)
                .append(" of them junctions. Rail chunks pending ")
                .append(pending)
                .append(", chunks queued ")
                .append(queued)
                .append(". Curve sites written ")
                .append(LostCityTrackLinks.get(level).writtenCount())
                .append(", chunks queued for curves ")
                .append(LostCityCurveWriter.queued(level))
                .append('.');
        if (best < Double.MAX_VALUE) {
            text.append(String.format(
                    " Nearest node %.1f blocks away, in a graph of %d nodes.", Math.sqrt(best), bestSize));
        }
        BlockPos pos = BlockPos.containing(here);
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        BlockState state = chunk == null ? null : chunk.getBlockState(pos);
        if (state == null) {
            text.append(" The chunk at ").append(pos.toShortString()).append(" is not loaded.");
        } else if (state.getBlock() instanceof ITrackBlock track) {
            List<Vec3> axes = track.getTrackAxes(level, pos, state);
            boolean onGraph = !axes.isEmpty()
                    && TrackGraphHelper.getGraphLocationAt(
                                    level, pos, Direction.AxisDirection.POSITIVE, axes.getFirst())
                            != null;
            text.append(" The track at ")
                    .append(pos.toShortString())
                    .append(onGraph ? " is on a graph." : " is not on a graph.");
        }
        String message = text.toString();
        source.sendSuccess(() -> Component.literal(message), false);
        return graphs;
    }
}
