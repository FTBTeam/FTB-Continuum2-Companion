package dev.ftb.mods.ftbcontinuum2companion.firepit;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public record FirepitRecipe(Ingredient ingredient, ItemStack result) implements Recipe<RecipeInput> {
    public static final RecipeType<FirepitRecipe> TYPE = new RecipeType<>() {
        @Override
        public String toString() {
            return "firepit";
        }
    };

    public FirepitRecipe {
        if (result.getCount() != 1 || Block.byItem(result.getItem()) == Blocks.AIR)
            throw new IllegalArgumentException("Firepit recipe result must be exactly one placeable block");
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return input.size() > 0 && ingredient.test(input.getItem(0));
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    public Block resultBlock() {
        return Block.byItem(result.getItem());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FirepitRegistries.FIREPIT_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return TYPE;
    }

    public static final class Serializer implements RecipeSerializer<FirepitRecipe> {
        private static final MapCodec<FirepitRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                        Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(FirepitRecipe::ingredient),
                        ItemStack.CODEC.fieldOf("result").forGetter(FirepitRecipe::result))
                .apply(instance, FirepitRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, FirepitRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC,
                FirepitRecipe::ingredient,
                ItemStack.STREAM_CODEC,
                FirepitRecipe::result,
                FirepitRecipe::new);

        @Override
        public MapCodec<FirepitRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FirepitRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
