package dev.ftb.mods.ftbcontinuum2companion.timevault.menu;

import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVault;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVaultBlock;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVaultTier;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class TimeVaultMenu extends AbstractContainerMenu {
    private final TimeVaultTier tier;
    private final Component teamName;
    private final String eraKey;
    private final Container container;
    @Nullable
    private final TimeVaultViewContainer serverView;
    private final ContainerLevelAccess access;

    public TimeVaultMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory,
            TimeVaultTier.values()[buf.readVarInt() - 1],
            ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf),
            buf.readUtf(),
            null, ContainerLevelAccess.NULL);
    }

    public static TimeVaultMenu server(int containerId, Inventory playerInventory, MinecraftServer server,
                                       UUID teamId, TimeVaultTier tier, Component teamName, String eraKey,
                                       ContainerLevelAccess access) {
        return new TimeVaultMenu(containerId, playerInventory, tier, teamName, eraKey,
            new TimeVaultViewContainer(server, teamId, tier.capacity()), access);
    }

    private TimeVaultMenu(int containerId, Inventory playerInventory, TimeVaultTier tier, Component teamName,
                          String eraKey, @Nullable TimeVaultViewContainer serverView, ContainerLevelAccess access) {
        super(TimeVault.TIME_VAULT_MENU.get(), containerId);
        this.tier = tier;
        this.teamName = teamName;
        this.eraKey = eraKey;
        this.serverView = serverView;
        this.container = serverView != null ? serverView : new SimpleContainer(tier.capacity());
        this.access = access;

        int capacity = tier.capacity();
        int rows = vaultRows();
        for (int i = 0; i < capacity; i++) {
            int row = i / 9;
            int col = i % 9;
            int slotsInRow = Math.min(9, capacity - row * 9);
            int xOffset = ((9 - slotsInRow) * 18) / 2;
            addSlot(new VaultSlot(container, i, 8 + col * 18 + xOffset, 18 + row * 18));
        }

        int playerInvY = 103 + (rows - 4) * 18;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, playerInvY + row * 18));
            }
        }
        int hotbarY = 161 + (rows - 4) * 18;
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, hotbarY));
        }
    }

    public TimeVaultTier tier() {
        return tier;
    }

    public Component teamName() {
        return teamName;
    }

    public String eraKey() {
        return eraKey;
    }

    public int vaultRows() {
        return (tier.capacity() + 8) / 9;
    }

    public boolean isVaultSlotLocked(int index) {
        if (serverView != null) {
            return serverView.isLocked(index);
        }
        return false;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (clickType == ClickType.SWAP && (slotId < 0 || slotId >= slots.size())) {
            return;
        }
        if (clickType == ClickType.CLONE && slotId >= 0 && slotId < tier.capacity()) {
            return;
        }
        if (serverView != null) {
            serverView.pull();
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public void broadcastChanges() {
        if (serverView != null) {
            serverView.pull();
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int capacity = tier.capacity();
        if (index < capacity) {
            if (!moveItemStackTo(stack, capacity, capacity + 36, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!moveItemStackTo(stack, 0, capacity, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) ->
                level == player.level()
                    && level.isLoaded(pos)
                    && level.getBlockState(pos).getBlock() instanceof TimeVaultBlock vault
                    && vault.tier() == tier
                    && player.canInteractWithBlock(pos, 4.0),
            true);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (serverView != null) {
            serverView.push();
        }
    }

    private class VaultSlot extends Slot {
        VaultSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPickup(Player player) {
            return !isVaultSlotLocked(getContainerSlot());
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !isVaultSlotLocked(getContainerSlot());
        }
    }
}
