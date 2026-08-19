package dev.ftb.mods.ftbcontinuum2companion.timevault;

import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultPool;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ContainerItems;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;

import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.world.item.ItemStack;

public final class VaultRules {
    public static final int SLOT_LIMIT = 64;

    private VaultRules() {
    }

    public static boolean accepts(ItemStack stack, @Nullable Era itemEra, @Nullable Era vaultEra) {
        if (stack.isEmpty() || vaultEra == null) {
            return false;
        }
        if (stack.is(TimeVault.TEMPORAL_ANOMALY.get()) || ItemEraResolver.isForbidden(stack)) {
            return false;
        }
        if (ContainerItems.holdsItems(stack)) {
            return false;
        }
        return TimeVaultEras.visibleIn(itemEra, vaultEra);
    }

    public static boolean hidden(TimeVaultPool pool, int slot, Optional<Era> vaultEra) {
        if (vaultEra.isEmpty() || pool.isUnresolved(slot)) {
            return true;
        }
        if (pool.getStack(slot).isEmpty()) {
            return false;
        }
        Optional<Era> stored = TimeVaultEras.byId(pool.originEra(slot));
        return !TimeVaultEras.visibleIn(stored.orElse(null), vaultEra.get());
    }

    public static ItemStack maskedStack(TimeVaultPool pool, int slot) {
        if (pool.getStack(slot).isEmpty()) {
            return ItemStack.EMPTY;
        }
        return TemporalAnomalyItem.forEra(TimeVaultEras.byId(pool.originEra(slot)));
    }
}
