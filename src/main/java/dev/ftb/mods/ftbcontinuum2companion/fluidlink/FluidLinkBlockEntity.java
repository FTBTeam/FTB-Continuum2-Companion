package dev.ftb.mods.ftbcontinuum2companion.fluidlink;

import dev.ftb.mods.ftbcontinuum2companion.compat.CrossEraFluids;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public class FluidLinkBlockEntity extends BlockEntity {
    private static final int SYNC_INTERVAL = 10;
    private static final int DISPLAY_STEPS = 64;

    @Nullable
    private UUID owner;

    private DyeColor channel = DyeColor.WHITE;
    private FluidStack displayed = FluidStack.EMPTY;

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

    public FluidStack displayed() {
        return displayed;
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

    private FluidStack current() {
        FluidTank tank = tank();
        return tank == null ? FluidStack.EMPTY : tank.getFluid().copy();
    }

    private static int step(FluidStack stack) {
        if (stack.isEmpty()) {
            return -1;
        }
        return (int) ((long) stack.getAmount() * DISPLAY_STEPS / FluidLinkStorage.CAPACITY);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FluidLinkBlockEntity link) {
        if (level.getGameTime() % SYNC_INTERVAL != 0) {
            return;
        }
        FluidStack now = link.current();
        if (FluidStack.isSameFluidSameComponents(now, link.displayed) && step(now) == step(link.displayed)) {
            return;
        }
        link.displayed = now;
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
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
        if (tag.contains("Display")) {
            displayed = FluidStack.parseOptional(registries, tag.getCompound("Display"));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putString("Channel", channel.getSerializedName());
        if (level != null && !level.isClientSide) {
            displayed = current();
        }
        tag.put("Display", displayed.saveOptional(registries));
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
