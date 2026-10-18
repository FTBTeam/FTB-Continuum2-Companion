package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.machines.multiblocks.SimpleMember;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public record UpgradeSlotMember(ResourceLocation base, ResourceLocation upgrade) implements SimpleMember {
    @Override
    public boolean matchesState(BlockState state, BlockEntity blockEntity) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return base.equals(id) || upgrade.equals(id);
    }

    @Override
    public BlockState getPreviewState() {
        return BuiltInRegistries.BLOCK.get(base).defaultBlockState();
    }

    @Override
    public Ingredient getItemPreviewState(RegistryAccess registries) {
        return Ingredient.of(BuiltInRegistries.BLOCK.get(base), BuiltInRegistries.BLOCK.get(upgrade));
    }
}
