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

public record ClassicGenerator(
        CuboidGenerator.Band primary,
        CuboidGenerator.Band secondary,
        CuboidGenerator.Band between,
        CuboidGenerator.Band sporadic,
        int yRadius)
        implements VeinGenerator {
    public static final MapCodec<ClassicGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    CuboidGenerator.Band.CODEC.fieldOf("primary").forGetter(ClassicGenerator::primary),
                    CuboidGenerator.Band.CODEC.fieldOf("secondary").forGetter(ClassicGenerator::secondary),
                    CuboidGenerator.Band.CODEC.fieldOf("between").forGetter(ClassicGenerator::between),
                    CuboidGenerator.Band.CODEC.fieldOf("sporadic").forGetter(ClassicGenerator::sporadic),
                    Codec.INT.optionalFieldOf("y_radius", -1).forGetter(ClassicGenerator::yRadius))
            .apply(instance, ClassicGenerator::new));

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
        for (CuboidGenerator.Band band : List.of(primary, secondary, between, sporadic)) {
            out.addAll(band.targets());
        }
        return out;
    }

    @Override
    public Map<BlockPos, Block> generate(
            VeinContext context, RandomSource random, OreVeinDefinition definition, BlockPos origin) {
        Map<BlockPos, Block> out = new HashMap<>();
        int radius = Math.max(1, definition.clusterSize().sample(random) / 2);
        int ySize = yRadius > 0 ? yRadius : Math.max(1, radius / 2);
        int primaryLayers = primary.layersOr(4);
        int secondaryLayers = secondary.layersOr(3);
        int betweenLayers = between.layersOr(3);
        int startPrimary = secondaryLayers;
        int startBetween = secondaryLayers - betweenLayers / 2;
        float sporadicChance = definition.density() / Math.max(1, primaryLayers + secondaryLayers - 1);
        double rSq = (double) radius * radius;
        double ySq = (double) ySize * ySize;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -ySize; dy <= ySize; dy++) {
                int y = origin.getY() + dy;
                if (!context.insideBuildHeight(y)) {
                    continue;
                }
                int layer = dy + ySize;
                for (int dz = -radius; dz <= radius; dz++) {
                    double dist = (dx * dx + dz * dz) / rSq + (dy * dy) / ySq;
                    if (dist > 1.0) {
                        continue;
                    }
                    BlockPos pos = new BlockPos(origin.getX() + dx, y, origin.getZ() + dz);
                    if (layer >= startBetween
                            && layer < startBetween + betweenLayers
                            && random.nextFloat() <= definition.density() / 2.0F) {
                        place(out, pos, between, random);
                        continue;
                    }
                    if (layer >= startPrimary
                            && layer < startPrimary + primaryLayers
                            && random.nextFloat() <= definition.density()) {
                        place(out, pos, primary, random);
                        continue;
                    }
                    if (layer < startPrimary && random.nextFloat() <= definition.density()) {
                        place(out, pos, secondary, random);
                        continue;
                    }
                    if (random.nextFloat() <= sporadicChance) {
                        place(out, pos, sporadic, random);
                    }
                }
            }
        }
        return out;
    }

    private static void place(Map<BlockPos, Block> out, BlockPos pos, CuboidGenerator.Band band, RandomSource random) {
        VeinTarget target = VeinTarget.pick(band.targets(), random);
        if (target != null) {
            out.put(pos, target.block());
        }
    }
}
