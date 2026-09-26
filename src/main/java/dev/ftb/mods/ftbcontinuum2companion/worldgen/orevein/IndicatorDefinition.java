package dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.FloatProvider;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.block.Block;

public record IndicatorDefinition(Block block, IntProvider radius, FloatProvider density, Placement placement) {
    public static final Codec<IndicatorDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.optionalFieldOf("type", "surface").forGetter(d -> "surface"),
                    BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(IndicatorDefinition::block),
                    IntProvider.codec(0, 64)
                            .optionalFieldOf("radius", ConstantInt.of(5))
                            .forGetter(IndicatorDefinition::radius),
                    FloatProvider.codec(0.0F, 1.0F)
                            .optionalFieldOf("density", ConstantFloat.of(0.2F))
                            .forGetter(IndicatorDefinition::density),
                    Placement.CODEC
                            .optionalFieldOf("placement", Placement.SURFACE)
                            .forGetter(IndicatorDefinition::placement))
            .apply(
                    instance,
                    (type, block, radius, density, placement) ->
                            new IndicatorDefinition(block, radius, density, placement)));

    public List<BlockPos> columns(RandomSource random, BlockPos center) {
        int r = radius.sample(random);
        float d = density.sample(random);
        List<BlockPos> out = new ArrayList<>();
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z > r * r) {
                    continue;
                }
                if ((x == 0 && z == 0) || random.nextFloat() <= d) {
                    out.add(new BlockPos(center.getX() + x, center.getY(), center.getZ() + z));
                }
            }
        }
        return out;
    }

    public enum Placement implements StringRepresentable {
        SURFACE("surface"),
        ABOVE("above"),
        BELOW("below");

        public static final Codec<Placement> CODEC = StringRepresentable.fromEnum(Placement::values);

        private final String name;

        Placement(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
