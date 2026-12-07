package dev.ftb.mods.ftbcontinuum2companion.compat.ae2;

import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVault;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ContainerItems;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AeEraGate {
    private record CacheState(
            int generation, @Nullable String fallback, ConcurrentHashMap<Item, Optional<Era>> items) {}

    private static final Logger LOGGER = LoggerFactory.getLogger(AeEraGate.class);

    private static volatile CacheState cache = new CacheState(-1, null, new ConcurrentHashMap<>());

    private AeEraGate() {}

    public static void reportUnwrappedMenu(String menuClass, String storageClass, Era era) {
        LOGGER.debug(
                "[ae2] {} reached broadcastChanges holding an unwrapped {}; filtering for era {} at the call site",
                menuClass,
                storageClass,
                era.id());
    }

    public static boolean enabled() {
        return CompanionConfig.ae2EraGate() && !TimeVaultEras.all().isEmpty();
    }

    public static Optional<Era> viewerEra(Level level) {
        return TimeVaultEras.eraFor(level);
    }

    public static boolean isUnrestricted(@Nullable Era era) {
        if (era == null) {
            return true;
        }
        for (Era other : TimeVaultEras.all()) {
            if (other.order() > era.order()) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    public static Era actorEra(IActionSource source) {
        Player player = source.player().orElse(null);
        if (player != null) {
            return TimeVaultEras.eraFor(player.level()).orElse(null);
        }
        IActionHost machine = source.machine().orElse(null);
        if (machine != null) {
            IGridNode node = machine.getActionableNode();
            if (node != null && node.getLevel() != null) {
                return TimeVaultEras.eraFor(node.getLevel()).orElse(null);
            }
        }
        return null;
    }

    public static boolean isAnomaly(AEKey key) {
        return key instanceof AEItemKey itemKey && itemKey.getItem() == TimeVault.TEMPORAL_ANOMALY.get();
    }

    public static Optional<Era> itemEra(AEItemKey key) {
        int generation = TimeVaultEras.generation();
        String fallback = CompanionConfig.untaggedItemEra();
        CacheState state = cache;
        if (state.generation() != generation || !Objects.equals(fallback, state.fallback())) {
            state = new CacheState(generation, fallback, new ConcurrentHashMap<>());
            cache = state;
        }
        return state.items().computeIfAbsent(key.getItem(), item -> ItemEraResolver.resolve(new ItemStack(item)));
    }

    @Nullable
    public static String barredReason(AEItemKey key) {
        ItemStack stack = key.getReadOnlyStack();
        if (ItemEraResolver.isForbidden(stack)) {
            return "continuum2.temporal_anomaly.forbidden";
        }
        if (ContainerItems.holdsItems(stack)) {
            return "continuum2.temporal_anomaly.contents";
        }
        return null;
    }

    public static boolean isLocked(AEKey key, @Nullable Era actorEra) {
        if (!(key instanceof AEItemKey itemKey) || isUnrestricted(actorEra)) {
            return false;
        }
        if (ItemEraResolver.isForbidden(itemKey.getReadOnlyStack())
                || ContainerItems.holdsItems(itemKey.getReadOnlyStack())) {
            return true;
        }
        return !TimeVaultEras.visibleIn(itemEra(itemKey).orElse(null), actorEra);
    }

    public static boolean blockTransfer(AEKey key, IActionSource source) {
        if (!enabled() || !(key instanceof AEItemKey)) {
            return false;
        }
        if (isAnomaly(key)) {
            return true;
        }
        return isLocked(key, actorEra(source));
    }
}
