package dev.ftb.mods.ftbcontinuum2companion.timevault;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TimeVaultBlockEntity extends BlockEntity {
    public TimeVaultBlockEntity(BlockPos pos, BlockState state) {
        super(TimeVault.TIME_VAULT_BLOCK_ENTITY.get(), pos, state);
    }

    public TimeVaultTier tier() {
        return getBlockState().getBlock() instanceof TimeVaultBlock vault ? vault.tier() : TimeVaultTier.MK1;
    }
}
