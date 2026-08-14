package dev.ftb.mods.ftbcontinuum2companion.timevault;

import dev.ftb.mods.ftbcontinuum2companion.timevault.capability.TimeVaultItemHandler;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TimeVaultBlockEntity extends BlockEntity {
    private static final String OWNER_TAG = "OwnerTeam";

    private static final int COMPARATOR_POLL_TICKS = 20;

    @Nullable
    private UUID ownerTeam;
    @Nullable
    private TimeVaultItemHandler handler;
    private int lastAnalogSignal = -1;

    public TimeVaultBlockEntity(BlockPos pos, BlockState state) {
        super(TimeVault.TIME_VAULT_BLOCK_ENTITY.get(), pos, state);
    }

    public TimeVaultTier tier() {
        return getBlockState().getBlock() instanceof TimeVaultBlock vault ? vault.tier() : TimeVaultTier.MK1;
    }

    @Nullable
    public UUID ownerTeam() {
        return ownerTeam;
    }

    public void setOwnerTeam(@Nullable UUID ownerTeam) {
        if (Objects.equals(this.ownerTeam, ownerTeam)) {
            return;
        }
        this.ownerTeam = ownerTeam;
        setChanged();
        if (level != null) {
            level.invalidateCapabilities(worldPosition);
        }
    }

    public int analogSignal() {
        TimeVaultItemHandler current = itemHandler();
        return current == null ? 0 : current.analogSignal();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TimeVaultBlockEntity vault) {
        if (level.getGameTime() % COMPARATOR_POLL_TICKS != 0) {
            return;
        }
        int signal = vault.analogSignal();
        if (signal != vault.lastAnalogSignal) {
            vault.lastAnalogSignal = signal;
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
    }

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
