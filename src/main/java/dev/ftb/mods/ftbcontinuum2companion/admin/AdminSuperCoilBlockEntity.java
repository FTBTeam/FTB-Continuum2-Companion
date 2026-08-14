package dev.ftb.mods.ftbcontinuum2companion.admin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

public class AdminSuperCoilBlockEntity extends BlockEntity {
    private int rate = 1;
    private int availableThisTick;

    public AdminSuperCoilBlockEntity(BlockPos pos, BlockState state) {
        super(AdminSuperCoil.BLOCK_ENTITY.get(), pos, state);
    }

    public int getRate() {
        return rate;
    }

    public void setRate(int newRate) {
        rate = Math.max(1, newRate);
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AdminSuperCoilBlockEntity coil) {
        coil.availableThisTick = coil.rate;
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        for (Direction direction : Direction.values()) {
            if (coil.availableThisTick <= 0) {
                return;
            }
            IEnergyStorage neighbor = serverLevel.getCapability(
                Capabilities.EnergyStorage.BLOCK, pos.relative(direction), direction.getOpposite());
            if (neighbor != null && neighbor.canReceive()) {
                coil.availableThisTick -= neighbor.receiveEnergy(coil.availableThisTick, false);
            }
        }
    }

    public IEnergyStorage energyView() {
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int maxReceive, boolean simulate) {
                return 0;
            }

            @Override
            public int extractEnergy(int maxExtract, boolean simulate) {
                int extracted = Math.min(maxExtract, availableThisTick);
                if (extracted > 0 && !simulate) {
                    availableThisTick -= extracted;
                }
                return Math.max(0, extracted);
            }

            @Override
            public int getEnergyStored() {
                return Math.max(0, availableThisTick);
            }

            @Override
            public int getMaxEnergyStored() {
                return rate;
            }

            @Override
            public boolean canExtract() {
                return true;
            }

            @Override
            public boolean canReceive() {
                return false;
            }
        };
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Rate", rate);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Rate")) {
            rate = Math.max(1, tag.getInt("Rate"));
        }
    }
}
