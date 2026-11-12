package dev.ftb.mods.ftbcontinuum2companion.timevault;

import dev.ftb.mods.ftbcontinuum2companion.timevault.capability.TimeVaultItemHandler;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TeamLookup;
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
    private static final String PLACER_TAG = "Placer";

    private static final int COMPARATOR_POLL_TICKS = 20;

    @Nullable
    private UUID placer;

    @Nullable
    private TimeVaultItemHandler handler;

    private int lastAnalogSignal = -1;

    public TimeVaultBlockEntity(BlockPos pos, BlockState state) {
        super(TimeVault.TIME_VAULT_BLOCK_ENTITY.get(), pos, state);
    }

    public TimeVaultTier tier() {
        return getBlockState().getBlock() instanceof TimeVaultBlock vault ? vault.tier() : TimeVaultTier.MK1;
    }

    public TimeVaultFrequency frequency() {
        BlockState state = getBlockState();
        return state.hasProperty(TimeVaultBlock.FREQUENCY)
                ? state.getValue(TimeVaultBlock.FREQUENCY)
                : TimeVaultFrequency.BLUE;
    }

    @Nullable
    public UUID ownerTeam() {
        return placer == null ? null : TeamLookup.poolKeyFor(placer).orElse(null);
    }

    @Nullable
    public UUID placer() {
        return placer;
    }

    public void setPlacer(@Nullable UUID placer) {
        if (Objects.equals(this.placer, placer)) {
            return;
        }
        this.placer = placer;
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
        if (!tier().allowsAutomation() || ownerTeam() == null || level == null || level.isClientSide) {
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
        placer = tag.hasUUID(PLACER_TAG) ? tag.getUUID(PLACER_TAG) : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (placer != null) {
            tag.putUUID(PLACER_TAG, placer);
        }
    }
}
