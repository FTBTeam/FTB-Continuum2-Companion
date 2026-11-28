package dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein;

import com.mojang.serialization.Codec;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public enum OreVeinLayer implements StringRepresentable {
    STONE("stone"),
    DEEPSLATE("deepslate"),
    NETHERRACK("netherrack"),
    ENDSTONE("endstone"),
    ICE("ice");

    public static final Codec<OreVeinLayer> CODEC = StringRepresentable.fromEnum(OreVeinLayer::values);

    private final String name;

    OreVeinLayer(String name) {
        this.name = name;
    }

    public boolean accepts(BlockState state) {
        return switch (this) {
            case STONE, DEEPSLATE ->
                state.is(BlockTags.STONE_ORE_REPLACEABLES) || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
            case NETHERRACK -> state.is(BlockTags.BASE_STONE_NETHER);
            case ENDSTONE -> state.is(Blocks.END_STONE);
            case ICE ->
                state.is(Blocks.PACKED_ICE)
                        || state.is(Blocks.BLUE_ICE)
                        || state.is(Blocks.ICE)
                        || state.is(BlockTags.STONE_ORE_REPLACEABLES);
        };
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
