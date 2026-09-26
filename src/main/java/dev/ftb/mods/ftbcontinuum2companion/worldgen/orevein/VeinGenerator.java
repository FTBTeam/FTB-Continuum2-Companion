package dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.generator.ClassicGenerator;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.generator.CuboidGenerator;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.generator.DikeGenerator;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.generator.LayerGenerator;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.generator.VeinedGenerator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;

public interface VeinGenerator {
    Map<String, MapCodec<? extends VeinGenerator>> TYPES = Map.of(
            "veined", VeinedGenerator.CODEC,
            "layer", LayerGenerator.CODEC,
            "dike", DikeGenerator.CODEC,
            "cuboid", CuboidGenerator.CODEC,
            "classic", ClassicGenerator.CODEC);

    Codec<MapCodec<? extends VeinGenerator>> TYPE_CODEC = Codec.STRING.comapFlatMap(
            name -> {
                String key = name.contains(":") ? name.substring(name.indexOf(':') + 1) : name;
                MapCodec<? extends VeinGenerator> codec = TYPES.get(key);
                return codec == null
                        ? DataResult.error(() -> "Unknown ore vein generator " + name)
                        : DataResult.success(codec);
            },
            codec -> TYPES.entrySet().stream()
                    .filter(e -> e.getValue() == codec)
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElse("veined"));

    Codec<VeinGenerator> CODEC = TYPE_CODEC.dispatch(VeinGenerator::codec, Function.identity());

    MapCodec<? extends VeinGenerator> codec();

    Map<BlockPos, Block> generate(
            VeinContext context, RandomSource random, OreVeinDefinition definition, BlockPos origin);

    int horizontalRadius(OreVeinDefinition definition);

    List<VeinTarget> displayTargets();
}
