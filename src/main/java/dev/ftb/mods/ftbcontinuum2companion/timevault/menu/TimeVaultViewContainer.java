package dev.ftb.mods.ftbcontinuum2companion.timevault.menu;

import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVaultFrequency;
import dev.ftb.mods.ftbcontinuum2companion.timevault.VaultRules;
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
    private final TimeVaultFrequency frequency;
    private final int capacity;

    @Nullable
    private final String vaultEraId;

    private final NonNullList<ItemStack> view;
    private final NonNullList<ItemStack> snapshot;
    private final boolean[] lockedAtPull;
    private long lastPulledVersion = Long.MIN_VALUE;

    public TimeVaultViewContainer(
            MinecraftServer server,
            UUID teamId,
            TimeVaultFrequency frequency,
            int capacity,
            @Nullable String vaultEraId) {
        this.server = server;
        this.teamId = teamId;
        this.frequency = frequency;
        this.capacity = capacity;
        this.vaultEraId = vaultEraId;
        this.view = NonNullList.withSize(capacity, ItemStack.EMPTY);
        this.snapshot = NonNullList.withSize(capacity, ItemStack.EMPTY);
        this.lockedAtPull = new boolean[capacity];
        pull();
    }

    @Nullable
    private TimeVaultPool pool() {
        return TimeVaultStorage.get(server).pool(teamId, frequency);
    }

    public void pull() {
        TimeVaultPool pool = pool();
        long version = pool == null ? Long.MIN_VALUE + 1 : pool.version();
        if (version == lastPulledVersion) {
            return;
        }
        lastPulledVersion = version;
        for (int i = 0; i < capacity; i++) {
            if (pool == null || pool.isUnresolved(i)) {
                lockedAtPull[i] = true;
                view.set(i, ItemStack.EMPTY);
                snapshot.set(i, ItemStack.EMPTY);
                continue;
            }
            lockedAtPull[i] = isHidden(pool, i);
            ItemStack shown =
                    lockedAtPull[i] ? lockedDisplay(pool, i) : pool.getStack(i).copy();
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
        boolean stale = false;
        for (int i = 0; i < capacity; i++) {
            if (lockedAtPull[i]) {
                continue;
            }
            ItemStack current = view.get(i);
            if (ItemStack.matches(current, snapshot.get(i))) {
                continue;
            }
            if (!ItemStack.matches(pool.getStack(i), snapshot.get(i))) {
                stale = true;
                continue;
            }
            String era =
                    ItemStack.isSameItemSameComponents(pool.getStack(i), current) ? pool.originEra(i) : eraFor(current);
            if (pool.setStack(i, current.copy(), era)) {
                snapshot.set(i, current.copy());
                changed = true;
            }
        }
        if (changed) {
            TimeVaultStorage.get(server).markChanged(server);
        }
        if (stale) {
            pull();
        }
    }

    public UUID teamId() {
        return teamId;
    }

    public TimeVaultFrequency frequency() {
        return frequency;
    }

    public Optional<Era> vaultEra() {
        return TimeVaultEras.byId(vaultEraId);
    }

    protected boolean isHidden(TimeVaultPool pool, int slot) {
        return VaultRules.hidden(pool, slot, vaultEra());
    }

    protected ItemStack lockedDisplay(TimeVaultPool pool, int slot) {
        return VaultRules.maskedStack(pool, slot);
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
    public void clearContent() {}
}
