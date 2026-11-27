package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import aztech.modern_industrialization.inventory.MIInventory;
import aztech.modern_industrialization.machines.BEP;
import aztech.modern_industrialization.machines.MachineComponent;
import aztech.modern_industrialization.machines.blockentities.hatches.FluidHatch;
import aztech.modern_industrialization.machines.gui.MachineGuiParameters;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.fluid.FluidVariant;
import dev.ftb.mods.ftbcontinuum2companion.compat.CrossEraFluids;
import dev.ftb.mods.ftbcontinuum2companion.fluidlink.FluidLinkBlock;
import dev.ftb.mods.ftbcontinuum2companion.fluidlink.FluidLinkStorage;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public class FluidLinkHatch extends FluidHatch {
    private final boolean input;
    private final Link link = new Link();

    public FluidLinkHatch(BEP bep, MachineGuiParameters guiParams, boolean input, MIInventory inventory) {
        super(bep, guiParams, input, true, inventory);
        this.input = input;
        registerComponents(link);
    }

    @Override
    public void onPlaced(@Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(placer, itemStack);
        if (placer instanceof ServerPlayer player) {
            link.owner = FluidLinkBlock.ownerFor(player);
            setChanged();
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(Player player, InteractionHand hand, Direction face) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof DyeItem dye)) {
            return super.useItemOn(player, hand, face);
        }
        if (!level.isClientSide) {
            if (link.owner == null && player instanceof ServerPlayer serverPlayer) {
                link.owner = FluidLinkBlock.ownerFor(serverPlayer);
            }
            ConfigurableFluidStack slot = getInventory().getFluidStacks().getFirst();
            FluidTank previous = tank();
            if (previous != null && link.channel != dye.getDyeColor()) {
                push(previous, slot);
            }
            link.channel = dye.getDyeColor();
            FluidTank next = tank();
            if (next != null) {
                if (input) {
                    pull(next, slot);
                } else {
                    push(next, slot);
                }
            }
            setChanged();
            sync(false);
            player.displayClientMessage(
                    Component.translatable(
                            "continuum2.fluid_link.channel_set", FluidLinkBlock.channelName(link.channel)),
                    true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    public DyeColor channel() {
        return link.channel;
    }

    @Nullable
    public UUID owner() {
        return link.owner;
    }

    public boolean works() {
        return link.owner != null && CrossEraFluids.sharedEra(level);
    }

    @Nullable
    private FluidTank tank() {
        if (!works() || !(level instanceof ServerLevel server)) {
            return null;
        }
        return FluidLinkStorage.get(server.getServer()).tank(link.owner, link.channel);
    }

    @Override
    protected void tickTransfer() {
        super.tickTransfer();
        FluidTank tank = tank();
        if (tank == null) {
            return;
        }
        ConfigurableFluidStack slot = getInventory().getFluidStacks().getFirst();
        if (input) {
            pull(tank, slot);
        } else {
            push(tank, slot);
        }
    }

    private static void pull(FluidTank tank, ConfigurableFluidStack slot) {
        FluidStack stored = tank.getFluid();
        long space = slot.getRemainingSpace();
        if (stored.isEmpty() || space <= 0) {
            return;
        }
        FluidVariant variant = FluidVariant.of(stored);
        if (!slot.isResourceBlank() && !slot.getResource().equals(variant)) {
            return;
        }
        if (!slot.isResourceAllowedByLock(variant)) {
            return;
        }
        int amount = (int) Math.min(space, stored.getAmount());
        FluidStack drained = tank.drain(amount, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) {
            return;
        }
        if (slot.isResourceBlank()) {
            slot.setKey(variant);
        }
        slot.increment(drained.getAmount());
    }

    private static void push(FluidTank tank, ConfigurableFluidStack slot) {
        if (slot.isResourceBlank() || slot.getAmount() <= 0) {
            return;
        }
        int amount = (int) Math.min(Integer.MAX_VALUE, slot.getAmount());
        int filled = tank.fill(slot.getResource().toStack(amount), IFluidHandler.FluidAction.EXECUTE);
        if (filled > 0) {
            slot.decrement(filled);
        }
    }

    private static final class Link implements MachineComponent {
        @Nullable
        private UUID owner;

        private DyeColor channel = DyeColor.WHITE;

        @Override
        public void writeNbt(CompoundTag tag, HolderLookup.Provider registries) {
            if (owner != null) {
                tag.putUUID("linkOwner", owner);
            }
            tag.putString("linkChannel", channel.getSerializedName());
        }

        @Override
        public void readNbt(CompoundTag tag, HolderLookup.Provider registries, boolean isUpgradingMachine) {
            owner = tag.hasUUID("linkOwner") ? tag.getUUID("linkOwner") : null;
            DyeColor read = DyeColor.byName(tag.getString("linkChannel"), null);
            channel = read == null ? DyeColor.WHITE : read;
        }
    }
}
