package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.machines.multiblocks.SimpleMember;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public record UpgradeSlotMember(ResourceLocation base, List<ResourceLocation> upgrades) implements SimpleMember {
    @Override
    public boolean matchesState(BlockState state, BlockEntity blockEntity) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return base.equals(id) || upgrades.contains(id);
    }

    @Override
    public BlockState getPreviewState() {
        return BuiltInRegistries.BLOCK.get(base).defaultBlockState();
    }

    @Override
    public Ingredient getItemPreviewState(RegistryAccess registries) {
        ItemLike[] blocks = new ItemLike[upgrades.size() + 1];
        blocks[0] = BuiltInRegistries.BLOCK.get(base);
        for (int i = 0; i < upgrades.size(); i++) {
            blocks[i + 1] = BuiltInRegistries.BLOCK.get(upgrades.get(i));
        }
        return Ingredient.of(blocks);
    }
}
