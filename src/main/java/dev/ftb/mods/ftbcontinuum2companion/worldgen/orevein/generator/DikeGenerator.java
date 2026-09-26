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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;

public record DikeGenerator(List<Entry> blocks, int minY, int maxY) implements VeinGenerator {
    public static final MapCodec<DikeGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Entry.CODEC.listOf().fieldOf("blocks").forGetter(DikeGenerator::blocks),
                    Codec.INT.fieldOf("min_y").forGetter(DikeGenerator::minY),
                    Codec.INT.fieldOf("max_y").forGetter(DikeGenerator::maxY))
            .apply(instance, DikeGenerator::new));

    public record Entry(Block block, int weight, int minY, int maxY) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(Entry::block),
                        Codec.intRange(1, Integer.MAX_VALUE)
                                .optionalFieldOf("weight", 1)
                                .forGetter(Entry::weight),
                        Codec.INT.optionalFieldOf("min_y", Integer.MIN_VALUE).forGetter(Entry::minY),
                        Codec.INT.optionalFieldOf("max_y", Integer.MAX_VALUE).forGetter(Entry::maxY))
                .apply(instance, Entry::new));
    }

    private static final double NOISE_SCALE = 1.0 / 6.0;

    @Override
    public MapCodec<? extends VeinGenerator> codec() {
        return CODEC;
    }

    @Override
    public int horizontalRadius(OreVeinDefinition definition) {
        return Mth.ceil(Math.sqrt(definition.clusterSize().getMaxValue()));
    }

    @Override
    public List<VeinTarget> displayTargets() {
        List<VeinTarget> out = new ArrayList<>();
        for (Entry entry : blocks) {
            out.add(new VeinTarget(entry.block(), entry.weight()));
        }
        return out;
    }

    @Override
    public Map<BlockPos, Block> generate(
            VeinContext context, RandomSource random, OreVeinDefinition definition, BlockPos origin) {
        Map<BlockPos, Block> out = new HashMap<>();
        int size = definition.clusterSize().sample(random);
        int radius = Mth.ceil(size / 2.0F);
        double radiusSq = radius * 2.0;
        int x0 = origin.getX() + random.nextInt(16) - 8;
        int z0 = origin.getZ() + random.nextInt(16) - 8;
        double noiseOffset = random.nextInt(4096);
        for (int y = minY; y <= maxY; y++) {
            if (!context.insideBuildHeight(y)) {
                continue;
            }
            List<VeinTarget> pool = new ArrayList<>();
            for (Entry entry : blocks) {
                if (y >= entry.minY() && y <= entry.maxY()) {
                    pool.add(new VeinTarget(entry.block(), entry.weight()));
                }
            }
            if (pool.isEmpty()) {
                continue;
            }
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz > radiusSq) {
                        continue;
                    }
                    double value = context.dikeNoise()
                            .getValue(
                                    (dx + noiseOffset) * NOISE_SCALE,
                                    y * NOISE_SCALE,
                                    (dz + noiseOffset) * NOISE_SCALE);
                    if (value < 0.35 || random.nextFloat() > definition.density()) {
                        continue;
                    }
                    VeinTarget target = VeinTarget.pick(pool, random);
                    if (target != null) {
                        out.put(new BlockPos(x0 + dx, y, z0 + dz), target.block());
                    }
                }
            }
        }
        return out;
    }
}
