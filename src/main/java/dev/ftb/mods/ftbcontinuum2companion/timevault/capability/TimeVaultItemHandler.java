package dev.ftb.mods.ftbcontinuum2companion.timevault.capability;

import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVaultBlockEntity;
import dev.ftb.mods.ftbcontinuum2companion.timevault.VaultRules;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultPool;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultStorage;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

public class TimeVaultItemHandler implements IItemHandler {
    private final TimeVaultBlockEntity blockEntity;

    public TimeVaultItemHandler(TimeVaultBlockEntity blockEntity) {
        this.blockEntity = blockEntity;
    }

    @Nullable
    private MinecraftServer server() {
        return blockEntity.getLevel() == null ? null : blockEntity.getLevel().getServer();
    }

    private Optional<Era> vaultEra() {
        return blockEntity.getLevel() == null ? Optional.empty() : TimeVaultEras.eraFor(blockEntity.getLevel());
    }

    @Nullable
    private TimeVaultPool pool() {
        MinecraftServer server = server();
        UUID team = blockEntity.ownerTeam();
        if (server == null || team == null) {
            return null;
        }
        return TimeVaultStorage.get(server).pool(team, blockEntity.frequency());
    }

    private int capacity() {
        return blockEntity.tier().capacity();
    }

    private static boolean accepts(ItemStack stack, Optional<Era> vault) {
        return VaultRules.accepts(stack, ItemEraResolver.resolve(stack).orElse(null), vault.orElse(null));
    }

    @Override
    public int getSlots() {
        if (vaultEra().isEmpty() || pool() == null) {
            return 0;
        }
        return capacity();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        TimeVaultPool pool = pool();
        Optional<Era> vault = vaultEra();
        if (pool == null || vault.isEmpty() || slot < 0 || slot >= capacity()) {
            return ItemStack.EMPTY;
        }
        if (VaultRules.hidden(pool, slot, vault)) {
            return VaultRules.maskedStack(pool, slot);
        }
        return pool.getStack(slot).copy();
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        TimeVaultPool pool = pool();
        Optional<Era> vault = vaultEra();
        if (pool == null
                || vault.isEmpty()
                || slot < 0
                || slot >= capacity()
                || stack.isEmpty()
                || !accepts(stack, vault)) {
            return stack;
        }
        if (VaultRules.hidden(pool, slot, vault)) {
            return stack;
        }

        ItemStack existing = pool.getStack(slot);
        int limit = Math.min(getSlotLimit(slot), stack.getMaxStackSize());
        if (!existing.isEmpty()) {
            if (!ItemStack.isSameItemSameComponents(existing, stack)) {
                return stack;
            }
            if (!Objects.equals(pool.originEra(slot), ItemEraResolver.resolveId(stack))) {
                return stack;
            }
            limit -= existing.getCount();
        }
        if (limit <= 0) {
            return stack;
        }

        int moved = Math.min(limit, stack.getCount());
        if (!simulate) {
            ItemStack updated = existing.isEmpty() ? stack.copyWithCount(moved) : existing.copy();
            if (!existing.isEmpty()) {
                updated.grow(moved);
            }
            String era = existing.isEmpty() ? ItemEraResolver.resolveId(stack) : pool.originEra(slot);
            if (!pool.setStack(slot, updated, era)) {
                return stack;
            }
            markDirty();
        }
        return moved >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        TimeVaultPool pool = pool();
        Optional<Era> vault = vaultEra();
        if (pool == null || vault.isEmpty() || slot < 0 || slot >= capacity() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        if (VaultRules.hidden(pool, slot, vault)) {
            return ItemStack.EMPTY;
        }
        ItemStack existing = pool.getStack(slot);
        if (existing.isEmpty()) {
            return ItemStack.EMPTY;
        }

        int taken = Math.min(amount, existing.getCount());
        ItemStack result = existing.copyWithCount(taken);
        if (!simulate) {
            ItemStack remainder = existing.getCount() - taken <= 0
                    ? ItemStack.EMPTY
                    : existing.copyWithCount(existing.getCount() - taken);
            if (!pool.setStack(slot, remainder, remainder.isEmpty() ? null : pool.originEra(slot))) {
                return ItemStack.EMPTY;
            }
            markDirty();
        }
        return result;
    }

    @Override
    public int getSlotLimit(int slot) {
        return VaultRules.SLOT_LIMIT;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        TimeVaultPool pool = pool();
        Optional<Era> vault = vaultEra();
        return pool != null
                && vault.isPresent()
                && slot >= 0
                && slot < capacity()
                && !VaultRules.hidden(pool, slot, vault)
                && accepts(stack, vault);
    }

    public int analogSignal() {
        TimeVaultPool pool = pool();
        Optional<Era> vault = vaultEra();
        int slots = capacity();
        if (pool == null || vault.isEmpty() || slots == 0) {
            return 0;
        }
        float proportion = 0F;
        boolean any = false;
        for (int slot = 0; slot < slots; slot++) {
            if (VaultRules.hidden(pool, slot, vault)) {
                continue;
            }
            ItemStack stack = pool.getStack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            proportion += (float) stack.getCount() / Math.min(VaultRules.SLOT_LIMIT, stack.getMaxStackSize());
            any = true;
        }
        if (!any) {
            return 0;
        }
        return Mth.floor((proportion / slots) * 14F) + 1;
    }

    private void markDirty() {
        MinecraftServer server = server();
        if (server != null) {
            TimeVaultStorage.get(server).markChanged(server);
        }
    }
}
