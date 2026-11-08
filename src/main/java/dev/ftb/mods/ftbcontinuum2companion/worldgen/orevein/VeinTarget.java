package dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public record VeinTarget(Block block, int weight) {
    public static final Codec<VeinTarget> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(VeinTarget::block),
                    Codec.intRange(1, Integer.MAX_VALUE)
                            .optionalFieldOf("weight", 1)
                            .forGetter(VeinTarget::weight))
            .apply(instance, VeinTarget::new));

    public static final Codec<List<VeinTarget>> LIST_CODEC = Codec.withAlternative(
            CODEC.listOf(),
            BuiltInRegistries.BLOCK
                    .byNameCodec()
                    .listOf()
                    .xmap(
                            blocks -> blocks.stream()
                                    .map(b -> new VeinTarget(b, 1))
                                    .toList(),
                            targets -> targets.stream().map(VeinTarget::block).toList()));

    public static final Codec<List<VeinTarget>> SINGLE_OR_LIST_CODEC = Codec.withAlternative(
            LIST_CODEC,
            BuiltInRegistries.BLOCK
                    .byNameCodec()
                    .xmap(
                            b -> List.of(new VeinTarget(b, 1)),
                            list -> list.getFirst().block()));

    public static VeinTarget pick(List<VeinTarget> targets, RandomSource random) {
        int total = 0;
        for (VeinTarget t : targets) {
            total += t.weight;
        }
        if (total <= 0) {
            return null;
        }
        int roll = random.nextInt(total);
        for (VeinTarget t : targets) {
            roll -= t.weight;
            if (roll < 0) {
                return t;
            }
        }
        return targets.getLast();
    }

    public static BlockState stateFor(Block base, BlockState replaced) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(base);
        boolean deep = replaced.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
        String path = id.getPath();
        boolean deepVariant = path.startsWith("deepslate_") || path.contains("_deepslate_");
        if (deep == deepVariant) {
            return base.defaultBlockState();
        }
        List<String> candidates = deep
                ? List.of("deepslate_" + path, path.replace("_ore", "_deepslate_ore"))
                : List.of(path.replaceFirst("^deepslate_", ""), path.replace("_deepslate_", "_"));
        for (String candidate : candidates) {
            if (!candidate.equals(path)) {
                Optional<Block> found = lookup(id.withPath(candidate));
                if (found.isPresent()) {
                    return found.get().defaultBlockState();
                }
            }
        }
        return base.defaultBlockState();
    }

    private static Optional<Block> lookup(ResourceLocation id) {
        return BuiltInRegistries.BLOCK.getOptional(id);
    }
}
