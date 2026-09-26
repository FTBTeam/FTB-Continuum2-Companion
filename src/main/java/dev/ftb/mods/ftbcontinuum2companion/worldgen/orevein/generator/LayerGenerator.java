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

public record LayerGenerator(List<List<Layer>> layerPatterns) implements VeinGenerator {
    public static final MapCodec<LayerGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Layer.CODEC.listOf().listOf().fieldOf("layer_patterns").forGetter(LayerGenerator::layerPatterns))
            .apply(instance, LayerGenerator::new));

    public record Layer(List<VeinTarget> targets, int minSize, int maxSize, int weight) {
        public static final Codec<Layer> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        VeinTarget.SINGLE_OR_LIST_CODEC.fieldOf("targets").forGetter(Layer::targets),
                        Codec.intRange(0, Integer.MAX_VALUE)
                                .optionalFieldOf("min_size", 1)
                                .forGetter(Layer::minSize),
                        Codec.intRange(0, Integer.MAX_VALUE)
                                .optionalFieldOf("max_size", 1)
                                .forGetter(Layer::maxSize),
                        Codec.intRange(0, Integer.MAX_VALUE)
                                .optionalFieldOf("weight", 1)
                                .forGetter(Layer::weight))
                .apply(instance, Layer::new));

        int rollThickness(RandomSource random) {
            int span = Math.max(0, maxSize - minSize);
            return Math.max(1, minSize + random.nextInt(span + 1));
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
        for (List<Layer> pattern : layerPatterns) {
            for (Layer layer : pattern) {
                for (VeinTarget target : layer.targets()) {
                    out.add(new VeinTarget(target.block(), target.weight() * layer.weight()));
                }
            }
        }
        return out;
    }

    @Override
    public Map<BlockPos, Block> generate(
            VeinContext context, RandomSource random, OreVeinDefinition definition, BlockPos origin) {
        Map<BlockPos, Block> out = new HashMap<>();
        if (layerPatterns.isEmpty()) {
            return out;
        }
        List<Layer> pattern = layerPatterns.get(random.nextInt(layerPatterns.size()));
        if (pattern.isEmpty()) {
            return out;
        }
        int size = definition.clusterSize().sample(random);
        int radius = Mth.ceil(size / 2.0F);
        int diameter = radius * 2 + 1;
        int layerAxis = random.nextInt(3);
        int slantAxis = random.nextInt(3);
        float slope = random.nextFloat() * 0.75F;
        List<Layer> resolved = new ArrayList<>();
        List<Float> diameterScale = new ArrayList<>();
        Layer previous = null;
        for (int dx = 0; dx < diameter; dx++) {
            float fx = dx * 2.0F / diameter - 1.0F;
            float fx2 = fx * fx;
            if (fx2 > 1.0F) {
                continue;
            }
            for (int dy = 0; dy < diameter; dy++) {
                float fy = dy * 2.0F / diameter - 1.0F;
                float fy2 = fy * fy;
                if (fx2 + fy2 > 1.0F) {
                    continue;
                }
                int y = origin.getY() - radius + dy;
                if (!context.insideBuildHeight(y)) {
                    continue;
                }
                for (int dz = 0; dz < diameter; dz++) {
                    float fz = dz * 2.0F / diameter - 1.0F;
                    float fz2 = fz * fz;
                    float distance = fx2 + fy2 + fz2;
                    if (distance > 1.0F) {
                        continue;
                    }
                    int along = layerAxis == 0 ? dz : layerAxis == 1 ? dx : dy;
                    if (slantAxis != layerAxis) {
                        int slant = slantAxis == 0 ? dz : slantAxis == 1 ? dx : dy;
                        along += Mth.floor(slant * slope);
                    }
                    while (along >= resolved.size()) {
                        Layer next = rollNext(pattern, previous, random);
                        float scale = random.nextFloat() * 0.5F + 0.5F;
                        int thickness = next.rollThickness(random);
                        for (int i = 0; i < thickness; i++) {
                            resolved.add(next);
                            diameterScale.add(scale);
                        }
                        previous = next;
                    }
                    if (distance > diameterScale.get(along)) {
                        continue;
                    }
                    if (random.nextFloat() > definition.density()) {
                        continue;
                    }
                    VeinTarget target = VeinTarget.pick(resolved.get(along).targets(), random);
                    if (target != null) {
                        out.put(
                                new BlockPos(origin.getX() - radius + dx, y, origin.getZ() - radius + dz),
                                target.block());
                    }
                }
            }
        }
        return out;
    }

    private static Layer rollNext(List<Layer> pattern, Layer previous, RandomSource random) {
        if (pattern.size() == 1) {
            return pattern.getFirst();
        }
        int total = 0;
        for (Layer layer : pattern) {
            if (layer != previous) {
                total += layer.weight();
            }
        }
        if (total <= 0) {
            return pattern.get(random.nextInt(pattern.size()));
        }
        int roll = random.nextInt(total);
        for (Layer layer : pattern) {
            if (layer == previous) {
                continue;
            }
            roll -= layer.weight();
            if (roll < 0) {
                return layer;
            }
        }
        return pattern.getLast();
    }
}
