package dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.generator;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeinDefinition;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.VeinContext;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.VeinGenerator;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.VeinTarget;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;

public record VeinedGenerator(
        List<VeinTarget> oreBlocks,
        List<VeinTarget> rareBlocks,
        float rareBlockChance,
        int minY,
        int maxY,
        float veininessThreshold,
        int edgeRoundoffBegin,
        double maxEdgeRoundoff,
        float minRichness,
        float maxRichness,
        float maxRichnessThreshold)
        implements VeinGenerator {
    public static final MapCodec<VeinedGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    VeinTarget.LIST_CODEC.fieldOf("ore_blocks").forGetter(VeinedGenerator::oreBlocks),
                    VeinTarget.LIST_CODEC
                            .optionalFieldOf("rare_blocks", List.of())
                            .forGetter(VeinedGenerator::rareBlocks),
                    Codec.FLOAT.optionalFieldOf("rare_block_chance", 0.02F).forGetter(VeinedGenerator::rareBlockChance),
                    Codec.INT.fieldOf("min_y").forGetter(VeinedGenerator::minY),
                    Codec.INT.fieldOf("max_y").forGetter(VeinedGenerator::maxY),
                    Codec.FLOAT
                            .optionalFieldOf("veininess_threshold", 0.4F)
                            .forGetter(VeinedGenerator::veininessThreshold),
                    Codec.INT.optionalFieldOf("edge_roundoff_begin", 20).forGetter(VeinedGenerator::edgeRoundoffBegin),
                    Codec.DOUBLE.optionalFieldOf("max_edge_roundoff", 0.2).forGetter(VeinedGenerator::maxEdgeRoundoff),
                    Codec.FLOAT.optionalFieldOf("min_richness", 0.1F).forGetter(VeinedGenerator::minRichness),
                    Codec.FLOAT.optionalFieldOf("max_richness", 0.3F).forGetter(VeinedGenerator::maxRichness),
                    Codec.FLOAT
                            .optionalFieldOf("max_richness_threshold", 0.6F)
                            .forGetter(VeinedGenerator::maxRichnessThreshold))
            .apply(instance, VeinedGenerator::new));

    private static final double TOGGLE_SCALE = 1.0 / 24.0;
    private static final double RIDGE_SCALE = 1.0 / 10.0;
    private static final double RIDGE_WIDTH = 0.08;

    @Override
    public MapCodec<? extends VeinGenerator> codec() {
        return CODEC;
    }

    @Override
    public int horizontalRadius(OreVeinDefinition definition) {
        return Mth.ceil(definition.clusterSize().getMaxValue() / 2.0F);
    }

    @Override
    public List<VeinTarget> displayTargets() {
        List<VeinTarget> out = new ArrayList<>(oreBlocks);
        out.addAll(rareBlocks);
        return out;
    }

    @Override
    public Map<BlockPos, Block> generate(
            VeinContext context, RandomSource random, OreVeinDefinition definition, BlockPos origin) {
        Map<BlockPos, Block> out = new HashMap<>();
        int size = definition.clusterSize().sample(random);
        int radius = Mth.ceil(size / 2.0F);
        double noiseOffsetX = random.nextInt(4096);
        double noiseOffsetY = random.nextInt(4096);
        double noiseOffsetZ = random.nextInt(4096);
        double radiusSq = (double) radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                int y = origin.getY() + dy;
                if (y < minY || y > maxY || !context.insideBuildHeight(y)) {
                    continue;
                }
                for (int dz = -radius; dz <= radius; dz++) {
                    double distSq = dx * dx + dy * dy + dz * dz;
                    if (distSq > radiusSq) {
                        continue;
                    }
                    int x = origin.getX() + dx;
                    int z = origin.getZ() + dz;
                    double falloff = 1.0 - distSq / radiusSq;
                    double toggle = Math.abs(context.toggleNoise()
                                    .getValue(
                                            (x + noiseOffsetX) * TOGGLE_SCALE,
                                            (y + noiseOffsetY) * TOGGLE_SCALE,
                                            (z + noiseOffsetZ) * TOGGLE_SCALE))
                            * falloff;
                    int edgeDistance = Math.min(y - minY, maxY - y);
                    double edgeRoundoff = Mth.clampedMap(edgeDistance, 0.0, edgeRoundoffBegin, -maxEdgeRoundoff, 0.0);
                    if (toggle + edgeRoundoff < veininessThreshold) {
                        continue;
                    }
                    double ridge = Math.max(
                            Math.abs(context.ridgeNoiseA()
                                    .getValue(
                                            (x + noiseOffsetX) * RIDGE_SCALE,
                                            y * RIDGE_SCALE,
                                            (z + noiseOffsetZ) * RIDGE_SCALE)),
                            Math.abs(context.ridgeNoiseB()
                                    .getValue(
                                            (x + noiseOffsetZ) * RIDGE_SCALE,
                                            y * RIDGE_SCALE,
                                            (z + noiseOffsetX) * RIDGE_SCALE)));
                    if (ridge >= RIDGE_WIDTH) {
                        continue;
                    }
                    if (random.nextFloat() > definition.density()) {
                        continue;
                    }
                    double richness =
                            Mth.clampedMap(toggle, veininessThreshold, maxRichnessThreshold, minRichness, maxRichness);
                    if (random.nextFloat() >= richness) {
                        continue;
                    }
                    List<VeinTarget> pool =
                            !rareBlocks.isEmpty() && random.nextFloat() < rareBlockChance ? rareBlocks : oreBlocks;
                    VeinTarget target = VeinTarget.pick(pool, random);
                    if (target != null) {
                        out.put(new BlockPos(x, y, z), target.block());
                    }
                }
            }
        }
        return out;
    }
}
