package dev.ftb.mods.ftbcontinuum2companion.tori;

import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class MeteoricLodeBlockEntity extends BlockEntity {
    public static final int ORE_MULTIPLIER = 4;

    public static final TagKey<Block> FILLER =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("continuum2", "meteor_filler"));

    @Nullable
    private ResourceLocation meteor;

    private int charge;

    public MeteoricLodeBlockEntity(BlockPos pos, BlockState state) {
        super(Tori.LODE_BLOCK_ENTITY.get(), pos, state);
    }

    public static boolean isFiller(BlockState state) {
        return state.is(FILLER);
    }

    public void fill(ResourceLocation meteor, int charge) {
        this.meteor = meteor;
        this.charge = Math.max(0, charge);
        setChanged();
    }

    @Nullable
    public ResourceLocation meteor() {
        return meteor;
    }

    public int charge() {
        return charge;
    }

    public Optional<RecipeHolder<MeteorRecipe>> recipe(ServerLevel level) {
        return meteor == null ? Optional.empty() : Tori.meteor(level.getRecipeManager(), meteor);
    }

    public ItemStack roll(MeteorRecipe recipe, RandomSource random) {
        if (charge <= 0) {
            return ItemStack.EMPTY;
        }
        List<MeteorRecipe.Part> ores = recipe.composition().stream()
                .filter(part -> !isFiller(part.block().defaultBlockState()))
                .filter(part -> part.block().asItem() != Items.AIR)
                .toList();
        int total = ores.stream().mapToInt(MeteorRecipe.Part::weight).sum();
        if (total <= 0) {
            return ItemStack.EMPTY;
        }
        int roll = random.nextInt(total);
        for (MeteorRecipe.Part part : ores) {
            roll -= part.weight();
            if (roll < 0) {
                return new ItemStack(part.block());
            }
        }
        return new ItemStack(ores.getLast().block());
    }

    public void spend(ServerLevel level, MeteorRecipe recipe) {
        charge--;
        setChanged();
        if (charge > 0) {
            return;
        }
        BlockState spent = recipe.composition().stream()
                .map(part -> part.block().defaultBlockState())
                .filter(MeteoricLodeBlockEntity::isFiller)
                .findFirst()
                .orElse(Blocks.BASALT.defaultBlockState());
        level.setBlock(worldPosition, spent, 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (meteor != null) {
            tag.putString("Meteor", meteor.toString());
        }
        tag.putInt("Charge", charge);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        meteor = tag.contains("Meteor") ? ResourceLocation.tryParse(tag.getString("Meteor")) : null;
        charge = tag.getInt("Charge");
    }
}
