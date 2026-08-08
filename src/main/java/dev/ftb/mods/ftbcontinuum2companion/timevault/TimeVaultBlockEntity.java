package dev.ftb.mods.ftbcontinuum2companion.timevault;

import dev.ftb.mods.ftbcontinuum2companion.timevault.capability.TimeVaultItemHandler;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TimeVaultBlockEntity extends BlockEntity {
    private static final String OWNER_TAG = "OwnerTeam";

    @Nullable
    private UUID ownerTeam;
    @Nullable
    private TimeVaultItemHandler handler;

    public TimeVaultBlockEntity(BlockPos pos, BlockState state) {
        super(TimeVault.TIME_VAULT_BLOCK_ENTITY.get(), pos, state);
    }

    public TimeVaultTier tier() {
        return getBlockState().getBlock() instanceof TimeVaultBlock vault ? vault.tier() : TimeVaultTier.MK1;
    }

    /**
     * The team whose pool automation reads and writes. The menu resolves the team from the
     * interacting player instead, so this is only consulted by the item handler capability,
     * which has no player to ask.
     */
    @Nullable
    public UUID ownerTeam() {
        return ownerTeam;
    }

    public void setOwnerTeam(@Nullable UUID ownerTeam) {
        this.ownerTeam = ownerTeam;
        setChanged();
    }

    /**
     * One stable handler instance per block entity so capability identity never changes;
     * the handler itself caches nothing and resolves the pool and era on every call.
     */
    @Nullable
    public TimeVaultItemHandler itemHandler() {
        if (!tier().allowsAutomation() || ownerTeam == null || level == null || level.isClientSide) {
            return null;
        }
        if (handler == null) {
            handler = new TimeVaultItemHandler(this);
        }
        return handler;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ownerTeam = tag.hasUUID(OWNER_TAG) ? tag.getUUID(OWNER_TAG) : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (ownerTeam != null) {
            tag.putUUID(OWNER_TAG, ownerTeam);
        }
    }
}
