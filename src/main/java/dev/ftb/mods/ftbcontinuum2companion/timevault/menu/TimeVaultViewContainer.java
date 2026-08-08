package dev.ftb.mods.ftbcontinuum2companion.timevault.menu;

import dev.ftb.mods.ftbcontinuum2companion.timevault.TemporalAnomalyItem;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultPool;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultStorage;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;

import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.NonNullList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class TimeVaultViewContainer implements Container {
    private final MinecraftServer server;
    private final UUID teamId;
    private final int capacity;
    @Nullable
    private final String vaultEraId;
    private final NonNullList<ItemStack> view;
    private final NonNullList<ItemStack> snapshot;
    private final boolean[] lockedAtPull;

    public TimeVaultViewContainer(MinecraftServer server, UUID teamId, int capacity, @Nullable String vaultEraId) {
        this.server = server;
        this.teamId = teamId;
        this.capacity = capacity;
        this.vaultEraId = vaultEraId;
        this.view = NonNullList.withSize(capacity, ItemStack.EMPTY);
        this.snapshot = NonNullList.withSize(capacity, ItemStack.EMPTY);
        this.lockedAtPull = new boolean[capacity];
        pull();
    }

    @Nullable
    private TimeVaultPool pool() {
        return TimeVaultStorage.get(server).pool(teamId);
    }

    public void pull() {
        TimeVaultPool pool = pool();
        for (int i = 0; i < capacity; i++) {
            if (pool == null || pool.isUnresolved(i)) {
                lockedAtPull[i] = true;
                view.set(i, ItemStack.EMPTY);
                snapshot.set(i, ItemStack.EMPTY);
                continue;
            }
            lockedAtPull[i] = isHidden(pool, i);
            ItemStack shown = lockedAtPull[i] ? lockedDisplay(pool, i) : pool.getStack(i).copy();
            view.set(i, shown);
            snapshot.set(i, shown.copy());
        }
    }

    public void push() {
        TimeVaultPool pool = pool();
        if (pool == null) {
            return;
        }
        boolean changed = false;
        for (int i = 0; i < capacity; i++) {
            if (lockedAtPull[i]) {
                continue;
            }
            ItemStack current = view.get(i);
            if (ItemStack.matches(current, snapshot.get(i))) {
                continue;
            }
            String era = ItemStack.isSameItemSameComponents(pool.getStack(i), current) ? pool.originEra(i) : eraFor(current);
            if (pool.setStack(i, current.copy(), era)) {
                snapshot.set(i, current.copy());
                changed = true;
            }
        }
        if (changed) {
            TimeVaultStorage.get(server).markChangedAndFlush(server);
        }
    }

    public Optional<Era> vaultEra() {
        return TimeVaultEras.byId(vaultEraId);
    }

    public boolean isUnanchored() {
        return vaultEra().isEmpty();
    }

    /**
     * A slot is hidden when the vault has no era to view from, or when the stored stack
     * originates later than the era being viewed from.
     */
    protected boolean isHidden(TimeVaultPool pool, int slot) {
        Optional<Era> vault = vaultEra();
        if (vault.isEmpty()) {
            return true;
        }
        if (pool.getStack(slot).isEmpty()) {
            return false;
        }
        Optional<Era> stored = TimeVaultEras.byId(pool.originEra(slot));
        return !TimeVaultEras.visibleIn(stored.orElse(null), vault.get());
    }

    protected ItemStack lockedDisplay(TimeVaultPool pool, int slot) {
        if (pool.getStack(slot).isEmpty()) {
            return ItemStack.EMPTY;
        }
        return TemporalAnomalyItem.forEra(TimeVaultEras.byId(pool.originEra(slot)));
    }

    @Nullable
    protected String eraFor(ItemStack stack) {
        return ItemEraResolver.resolveId(stack);
    }

    public boolean isLocked(int slot) {
        return slot >= 0 && slot < capacity && lockedAtPull[slot];
    }

    @Override
    public int getContainerSize() {
        return capacity;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : view) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return view.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(view, slot, amount);
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(view, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        view.set(slot, stack);
        setChanged();
    }

    @Override
    public void setChanged() {
        push();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
    }
}
