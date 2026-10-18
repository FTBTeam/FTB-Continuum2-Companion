package dev.ftb.mods.ftbcontinuum2companion.tori;

import earth.terrarium.tempad.api.ActionType;
import earth.terrarium.tempad.api.tva_device.ChrononHandler;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;

final class ToriMetronomeLink implements ToriChronons.Link {
    private static final int FIRST_INTERVAL = 20;
    private static final int MAX_INTERVAL = 200;
    private static final ResourceLocation METRONOME_ID = ResourceLocation.fromNamespaceAndPath("tempad", "metronome");

    private final BooleanSupplier valid;
    private final int radius;
    private BlockCapabilityCache<ChrononHandler, Direction> cache;
    private long nextScan;
    private int interval = FIRST_INTERVAL;

    ToriMetronomeLink(BooleanSupplier valid, int radius) {
        this.valid = valid;
        this.radius = radius;
    }

    @Override
    public boolean linked() {
        return validate() != null;
    }

    @Override
    public void unlink() {
        cache = null;
        interval = FIRST_INTERVAL;
        nextScan = 0;
    }

    @Override
    public int draw(ServerLevel level, BlockPos center, int room, int rate) {
        ChrononHandler handler = validate();
        if (handler == null) {
            long now = level.getGameTime();
            if (now < nextScan) {
                return 0;
            }
            handler = scan(level, center);
            if (handler == null) {
                nextScan = now + interval;
                interval = Math.min(interval * 2, MAX_INTERVAL);
                return 0;
            }
            interval = FIRST_INTERVAL;
        }
        if (room <= 0) {
            return 0;
        }
        return Math.max(0, handler.extract(Math.min(room, rate), ActionType.Execute));
    }

    private ChrononHandler validate() {
        if (cache == null) {
            return null;
        }
        ChrononHandler handler = cache.getCapability();
        if (handler == null) {
            unlink();
        }
        return handler;
    }

    private ChrononHandler scan(ServerLevel level, BlockPos center) {
        Block target = BuiltInRegistries.BLOCK.get(METRONOME_ID);
        BlockCapability<ChrononHandler, Direction> capability = ChrononHandler.Capabilities.getBlock();
        BlockPos best = null;
        ChrononHandler bestHandler = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int chunkX = (center.getX() - radius) >> 4; chunkX <= (center.getX() + radius) >> 4; chunkX++) {
            for (int chunkZ = (center.getZ() - radius) >> 4; chunkZ <= (center.getZ() + radius) >> 4; chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity candidate : chunk.getBlockEntities().values()) {
                    if (candidate.isRemoved() || !candidate.getBlockState().is(target)) {
                        continue;
                    }
                    BlockPos pos = candidate.getBlockPos();
                    int dx = pos.getX() - center.getX();
                    int dy = pos.getY() - center.getY();
                    int dz = pos.getZ() - center.getZ();
                    if (Math.abs(dx) > radius || Math.abs(dy) > radius || Math.abs(dz) > radius) {
                        continue;
                    }
                    int distance = dx * dx + dy * dy + dz * dz;
                    if (distance >= bestDistance) {
                        continue;
                    }
                    ChrononHandler handler =
                            level.getCapability(capability, pos, candidate.getBlockState(), candidate, Direction.UP);
                    if (handler != null) {
                        best = pos;
                        bestHandler = handler;
                        bestDistance = distance;
                    }
                }
            }
        }
        if (best == null) {
            return null;
        }
        cache = BlockCapabilityCache.create(capability, level, best.immutable(), Direction.UP, valid, () -> {});
        return bestHandler;
    }
}
