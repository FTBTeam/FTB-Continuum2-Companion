package dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;

public record GeneratedVein(
        ResourceLocation id,
        OreVeinDefinition definition,
        BlockPos center,
        Map<ChunkPos, List<OrePlacement>> blocksByChunk,
        Map<ChunkPos, List<IndicatorPlacement>> indicatorsByChunk) {
    public record OrePlacement(BlockPos pos, Block block) {}

    public record IndicatorPlacement(BlockPos column, IndicatorDefinition indicator) {}

    public static GeneratedVein of(
            ResourceLocation id,
            OreVeinDefinition definition,
            BlockPos center,
            Map<BlockPos, Block> blocks,
            List<IndicatorPlacement> indicators) {
        Map<ChunkPos, List<OrePlacement>> byChunk = new HashMap<>();
        for (Map.Entry<BlockPos, Block> entry : blocks.entrySet()) {
            byChunk.computeIfAbsent(new ChunkPos(entry.getKey()), k -> new ArrayList<>())
                    .add(new OrePlacement(entry.getKey(), entry.getValue()));
        }
        Map<ChunkPos, List<IndicatorPlacement>> indicatorsByChunk = new HashMap<>();
        for (IndicatorPlacement placement : indicators) {
            indicatorsByChunk
                    .computeIfAbsent(new ChunkPos(placement.column()), k -> new ArrayList<>())
                    .add(placement);
        }
        return new GeneratedVein(id, definition, center, Map.copyOf(byChunk), Map.copyOf(indicatorsByChunk));
    }

    public List<OrePlacement> blocksIn(ChunkPos chunk) {
        return blocksByChunk.getOrDefault(chunk, List.of());
    }

    public List<IndicatorPlacement> indicatorsIn(ChunkPos chunk) {
        return indicatorsByChunk.getOrDefault(chunk, List.of());
    }
}
