package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.blocks.forgehammer.ForgeHammerBlock;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.ForgeHammerToolStore;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = ForgeHammerBlock.class, remap = false)
public abstract class ForgeHammerBlockToolDropMixin extends Block {
    protected ForgeHammerBlockToolDropMixin(Properties properties) {
        super(properties);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
            ForgeHammerToolStore.get(serverLevel).drop(serverLevel, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
