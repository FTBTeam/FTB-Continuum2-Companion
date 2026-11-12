package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class LostCitySeamConnections {
    private static final int MAX_CHUNKS_PER_TICK = 16;
    private static final Map<ResourceKey<Level>, LongLinkedOpenHashSet> QUEUE = new HashMap<>();

    private LostCitySeamConnections() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(LostCitySeamConnections::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(LostCitySeamConnections::onServerTick);
        NeoForge.EVENT_BUS.addListener(LostCitySeamConnections::onServerStopped);
    }

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (event.isNewChunk()
                && event.getLevel() instanceof ServerLevel level
                && event.getChunk() instanceof LevelChunk chunk) {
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
        LostCityTerrainCaps.clear();
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (!CompanionConfig.vanillaLostCitiesConnections()) {
            synchronized (QUEUE) {
                QUEUE.clear();
            }
            return;
        }
        int done = 0;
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
            while (done < MAX_CHUNKS_PER_TICK) {
                long key;
                synchronized (QUEUE) {
                    if (queue.isEmpty()) {
                        break;
                    }
                    key = queue.removeFirstLong();
                }
                done++;
                LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key));
                if (chunk != null) {
                    fixSeams(level, chunk);
                }
            }
        }
    }

    private static void fixSeams(ServerLevel level, LevelChunk chunk) {
        ChunkPos pos = chunk.getPos();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            LevelChunk other = level.getChunkSource().getChunkNow(pos.x + side.getStepX(), pos.z + side.getStepZ());
            if (other == null) {
                continue;
            }
            fixEdge(level, chunk, side);
            fixEdge(level, other, side.getOpposite());
        }
    }

    private static void fixEdge(ServerLevel level, LevelChunk chunk, Direction side) {
        ChunkPos pos = chunk.getPos();
        int fixedX = side == Direction.EAST ? pos.getMaxBlockX() : side == Direction.WEST ? pos.getMinBlockX() : 0;
        int fixedZ = side == Direction.SOUTH ? pos.getMaxBlockZ() : side == Direction.NORTH ? pos.getMinBlockZ() : 0;
        boolean alongX = side.getAxis() == Direction.Axis.Z;
        LevelChunkSection[] sections = chunk.getSections();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int index = 0; index < sections.length; index++) {
            LevelChunkSection section = sections[index];
            if (section.hasOnlyAir() || !section.maybeHas(LostCitySeamConnections::connects)) {
                continue;
            }
            int baseY = chunk.getSectionYFromSectionIndex(index) << 4;
            for (int i = 0; i < 16; i++) {
                int x = alongX ? pos.getMinBlockX() + i : fixedX;
                int z = alongX ? fixedZ : pos.getMinBlockZ() + i;
                for (int dy = 0; dy < 16; dy++) {
                    BlockState state = section.getBlockState(x & 15, dy, z & 15);
                    if (!connects(state)) {
                        continue;
                    }
                    cursor.set(x, baseY + dy, z);
                    if (!neighboursLoaded(level, cursor)) {
                        continue;
                    }
                    BlockState updated = Block.updateFromNeighbourShapes(state, level, cursor);
                    if (updated != state) {
                        level.setBlock(cursor, updated, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
    }

    private static boolean neighboursLoaded(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = pos.getX() + side.getStepX();
            int z = pos.getZ() + side.getStepZ();
            if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
                return false;
            }
        }
        return true;
    }

    private static boolean connects(BlockState state) {
        Block block = state.getBlock();
        return block instanceof CrossCollisionBlock || block instanceof WallBlock;
    }
}
