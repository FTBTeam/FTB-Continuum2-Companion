package dev.ftb.mods.ftbcontinuum2companion.timevault.data;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;

import javax.annotation.Nullable;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TimeVaultPool {
    public static final int SIZE = 108;

    private static final Logger LOGGER = LoggerFactory.getLogger(TimeVaultPool.class);

    private final NonNullList<ItemStack> stacks = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final String[] originEras = new String[SIZE];
    private final Map<Integer, CompoundTag> unresolved = new HashMap<>();
    private long version;

    public ItemStack getStack(int slot) {
        return stacks.get(slot);
    }

    @Nullable
    public String originEra(int slot) {
        return originEras[slot];
    }

    public boolean isUnresolved(int slot) {
        return unresolved.containsKey(slot);
    }

    public long version() {
        return version;
    }

    public boolean setStack(int slot, ItemStack stack, @Nullable String originEra) {
        if (slot < 0 || slot >= SIZE || unresolved.containsKey(slot)) {
            return false;
        }
        stacks.set(slot, stack);
        originEras[slot] = stack.isEmpty() ? null : originEra;
        version++;
        return true;
    }

    public boolean setOriginEra(int slot, @Nullable String originEra) {
        if (slot < 0 || slot >= SIZE || unresolved.containsKey(slot) || stacks.get(slot).isEmpty()) {
            return false;
        }
        originEras[slot] = originEra;
        version++;
        return true;
    }

    /**
     * Re-derives recorded origin eras against the currently loaded tags under the
     * "never reduce visibility" rule: a recorded era may only ever move earlier.
     * Entries with no recorded era predate the era system, so they take the earliest
     * era rather than the current tag, which could otherwise hide them retroactively.
     */
    public boolean reconcileEras(BiFunction<String, ItemStack, String> reconciler, @Nullable String earliest) {
        boolean changed = false;
        for (int slot = 0; slot < SIZE; slot++) {
            if (unresolved.containsKey(slot)) {
                continue;
            }
            ItemStack stack = stacks.get(slot);
            if (stack.isEmpty()) {
                if (originEras[slot] != null) {
                    originEras[slot] = null;
                    changed = true;
                }
                continue;
            }
            String updated = originEras[slot] == null ? earliest : reconciler.apply(originEras[slot], stack);
            if (!Objects.equals(originEras[slot], updated)) {
                originEras[slot] = updated;
                changed = true;
            }
        }
        if (changed) {
            version++;
        }
        return changed;
    }

    public boolean isEmpty() {
        if (!unresolved.isEmpty()) {
            return false;
        }
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public CompoundTag save(HolderLookup.Provider provider) {
        ListTag entries = new ListTag();
        for (int slot = 0; slot < SIZE; slot++) {
            CompoundTag raw = unresolved.get(slot);
            if (raw != null) {
                entries.add(raw.copy());
                continue;
            }
            ItemStack stack = stacks.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putInt("Slot", slot);
            entry.put("Item", stack.save(provider));
            String era = originEras[slot];
            if (era != null) {
                entry.putString("Era", era);
            }
            entries.add(entry);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("Entries", entries);
        return tag;
    }

    public static TimeVaultPool load(CompoundTag tag, HolderLookup.Provider provider) {
        TimeVaultPool pool = new TimeVaultPool();
        ListTag entries = tag.getList("Entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            int slot = entry.getInt("Slot");
            if (slot < 0 || slot >= SIZE) {
                LOGGER.error("[timevault] discarding pool entry with out-of-range slot {}", slot);
                continue;
            }
            try {
                ItemStack stack = ItemStack.parse(provider, entry.getCompound("Item")).orElse(ItemStack.EMPTY);
                if (stack.isEmpty()) {
                    pool.unresolved.put(slot, entry.copy());
                    LOGGER.warn("[timevault] slot {} holds an unresolvable item; preserving raw data and locking the slot", slot);
                    continue;
                }
                pool.stacks.set(slot, stack);
                pool.originEras[slot] = entry.contains("Era") ? entry.getString("Era") : null;
            } catch (Exception e) {
                pool.unresolved.put(slot, entry.copy());
                LOGGER.warn("[timevault] slot {} failed to parse; preserving raw data and locking the slot", slot, e);
            }
        }
        return pool;
    }
}
