package dev.ftb.mods.ftbcontinuum2companion.fluidlink;

import dev.ftb.mods.ftbcontinuum2companion.compat.CrossEraFluids;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public class FluidLinkBlockEntity extends BlockEntity {
    @Nullable
    private UUID owner;

    private DyeColor channel = DyeColor.WHITE;

    public FluidLinkBlockEntity(BlockPos pos, BlockState state) {
        super(FluidLink.BLOCK_ENTITY.get(), pos, state);
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    public DyeColor channel() {
        return channel;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        invalidateCapabilities();
        setChanged();
    }

    public void setChannel(DyeColor channel) {
        if (this.channel == channel) {
            return;
        }
        this.channel = channel;
        invalidateCapabilities();
        setChanged();
    }

    public boolean works() {
        return owner != null && CrossEraFluids.sharedEra(level);
    }

    @Nullable
    public FluidTank tank() {
        if (!(level instanceof ServerLevel server) || !works()) {
            return null;
        }
        return FluidLinkStorage.get(server.getServer()).tank(owner, channel);
    }

    @Nullable
    public IFluidHandler fluidHandler() {
        return tank();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putString("Channel", channel.getSerializedName());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        channel = DyeColor.byName(tag.getString("Channel"), DyeColor.WHITE);
    }
}
