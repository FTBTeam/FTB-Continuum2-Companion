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

public record CuboidGenerator(Band top, Band middle, Band bottom, Band spread, int minY, int maxY)
        implements VeinGenerator {
    public static final MapCodec<CuboidGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Band.CODEC.fieldOf("top").forGetter(CuboidGenerator::top),
                    Band.CODEC.fieldOf("middle").forGetter(CuboidGenerator::middle),
                    Band.CODEC.fieldOf("bottom").forGetter(CuboidGenerator::bottom),
                    Band.CODEC.fieldOf("spread").forGetter(CuboidGenerator::spread),
                    Codec.INT.optionalFieldOf("min_y", Integer.MIN_VALUE).forGetter(CuboidGenerator::minY),
                    Codec.INT.optionalFieldOf("max_y", Integer.MAX_VALUE).forGetter(CuboidGenerator::maxY))
            .apply(instance, CuboidGenerator::new));

    public record Band(List<VeinTarget> targets, int layers) {
        public static final Codec<Band> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        VeinTarget.SINGLE_OR_LIST_CODEC.fieldOf("targets").forGetter(Band::targets),
                        Codec.intRange(-1, Integer.MAX_VALUE)
                                .optionalFieldOf("layers", -1)
                                .forGetter(Band::layers))
                .apply(instance, Band::new));

        int layersOr(int fallback) {
            return layers < 0 ? fallback : layers;
        }
    }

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
        List<VeinTarget> out = new ArrayList<>();
        for (Band band : List.of(top, middle, bottom, spread)) {
            out.addAll(band.targets());
        }
        return out;
    }

    @Override
    public Map<BlockPos, Block> generate(
            VeinContext context, RandomSource random, OreVeinDefinition definition, BlockPos origin) {
        Map<BlockPos, Block> out = new HashMap<>();
        int size = definition.clusterSize().sample(random);
        int radius = Mth.ceil(size / 2.0F);
        int bottomLayers = bottom.layersOr(2);
        int middleLayers = middle.layersOr(3);
        int topLayers = top.layersOr(2);
        int total = bottomLayers + middleLayers + topLayers;
        int baseY = origin.getY() - total / 2;
        float spreadChance = definition.density() / Math.max(1, (topLayers + middleLayers - 1) / 2);
        for (int layer = 0; layer < total; layer++) {
            int y = baseY + layer;
            if (y < minY || y > maxY || !context.insideBuildHeight(y)) {
                continue;
            }
            Band band = layer < bottomLayers ? bottom : layer < bottomLayers + middleLayers ? middle : top;
            boolean edgeOfBand = layer == bottomLayers - 1 || layer == bottomLayers + middleLayers - 1;
            for (int dx = -radius; dx <= radius; dx++) {
                float wx = 1.0F - Math.abs(dx) / (float) (radius + 1);
                for (int dz = -radius; dz <= radius; dz++) {
                    float wz = 1.0F - Math.abs(dz) / (float) (radius + 1);
                    float weight = wx * wz;
                    BlockPos pos = new BlockPos(origin.getX() + dx, y, origin.getZ() + dz);
                    Band chosen = band;
                    if (edgeOfBand && random.nextBoolean()) {
                        chosen = band == bottom ? middle : top;
                    }
                    if (random.nextFloat() <= definition.density() * weight) {
                        VeinTarget target = VeinTarget.pick(chosen.targets(), random);
                        if (target != null) {
                            out.put(pos, target.block());
                            continue;
                        }
                    }
                    if (random.nextFloat() <= spreadChance * weight) {
                        VeinTarget target = VeinTarget.pick(spread.targets(), random);
                        if (target != null) {
                            out.put(pos, target.block());
                        }
                    }
                }
            }
        }
        return out;
    }
}
