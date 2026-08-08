package dev.ftb.mods.ftbcontinuum2companion.timevault.capability;

import dev.ftb.mods.ftbcontinuum2companion.timevault.TemporalAnomalyItem;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVault;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVaultBlockEntity;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultPool;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultStorage;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;

import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

import net.neoforged.neoforge.items.IItemHandler;

/**
 * Automation view of a team's pool, exposed on T3+ vaults only.
 *
 * Mirrors the menu's rules exactly: hidden slots report the inert placeholder rather than the
 * real stack (otherwise a comparator or storage bus standing in an earlier era could enumerate
 * the team's later-era items), extraction refuses hidden slots, and insertion applies the same
 * era check as {@code mayPlace}. Nothing is cached between calls.
 */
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
        return TimeVaultStorage.get(server).pool(team);
    }

    private boolean hidden(TimeVaultPool pool, int slot) {
        Optional<Era> vault = vaultEra();
        if (vault.isEmpty()) {
            return true;
        }
        if (pool.isUnresolved(slot)) {
            return true;
        }
        if (pool.getStack(slot).isEmpty()) {
            return false;
        }
        return !TimeVaultEras.visibleIn(TimeVaultEras.byId(pool.originEra(slot)).orElse(null), vault.get());
    }

    private boolean accepts(ItemStack stack) {
        if (stack.isEmpty() || stack.is(TimeVault.TEMPORAL_ANOMALY.get()) || ItemEraResolver.isForbidden(stack)) {
            return false;
        }
        Optional<Era> vault = vaultEra();
        return vault.isPresent()
            && TimeVaultEras.visibleIn(ItemEraResolver.resolve(stack).orElse(null), vault.get());
    }

    /**
     * Zero while unanchored, so automation in a dimension no era claims sees no inventory at all
     * rather than a wall of locked slots.
     */
    @Override
    public int getSlots() {
        if (vaultEra().isEmpty() || pool() == null) {
            return 0;
        }
        return blockEntity.tier().capacity();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        TimeVaultPool pool = pool();
        if (pool == null || slot < 0 || slot >= getSlots()) {
            return ItemStack.EMPTY;
        }
        if (hidden(pool, slot)) {
            return pool.getStack(slot).isEmpty()
                ? ItemStack.EMPTY
                : TemporalAnomalyItem.forEra(TimeVaultEras.byId(pool.originEra(slot)));
        }
        return pool.getStack(slot).copy();
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        TimeVaultPool pool = pool();
        if (pool == null || slot < 0 || slot >= getSlots() || stack.isEmpty() || !accepts(stack)) {
            return stack;
        }
        if (hidden(pool, slot)) {
            return stack;
        }

        ItemStack existing = pool.getStack(slot);
        int limit = Math.min(getSlotLimit(slot), stack.getMaxStackSize());
        if (!existing.isEmpty()) {
            if (!ItemStack.isSameItemSameComponents(existing, stack)) {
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
        if (pool == null || slot < 0 || slot >= getSlots() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        if (hidden(pool, slot)) {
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
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        TimeVaultPool pool = pool();
        return pool != null && slot >= 0 && slot < getSlots() && !hidden(pool, slot) && accepts(stack);
    }

    private void markDirty() {
        MinecraftServer server = server();
        if (server != null) {
            TimeVaultStorage.get(server).markChangedAndFlush(server);
        }
    }
}
