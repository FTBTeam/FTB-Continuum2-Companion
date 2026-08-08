package dev.ftb.mods.ftbcontinuum2companion.timevault.era;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;

import java.util.Comparator;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ItemEraResolver {
    public static final String TAG_NAMESPACE = "ftb";
    public static final String TAG_PREFIX = "era/";
    public static final String FORBIDDEN_TAG_PATH = "vault_forbidden";

    public static final TagKey<Item> VAULT_FORBIDDEN = TagKey.create(Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath(TAG_NAMESPACE, FORBIDDEN_TAG_PATH));

    private ItemEraResolver() {
    }

    public static TagKey<Item> tagFor(Era era) {
        return TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(TAG_NAMESPACE, TAG_PREFIX + era.id()));
    }

    /**
     * The era a stack originates from. When several era tags match, the earliest wins so that
     * a mis-tagged item errs toward being more visible rather than less.
     */
    public static Optional<Era> resolve(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        Era best = null;
        for (Era era : TimeVaultEras.all()) {
            if (stack.is(tagFor(era)) && (best == null || era.order() < best.order())) {
                best = era;
            }
        }
        if (best != null) {
            return Optional.of(best);
        }
        return fallbackEra();
    }

    @Nullable
    public static String resolveId(ItemStack stack) {
        return resolve(stack).map(Era::id).orElse(null);
    }

    /**
     * Origin era for an untagged item. If the configured era id does not resolve, fall back to the
     * latest era rather than the earliest: an unrecognised config value should leave items locked to
     * the far future, never leak them backwards into eras that must not have them.
     */
    public static Optional<Era> fallbackEra() {
        Optional<Era> configured = TimeVaultEras.byId(CompanionConfig.untaggedItemEra());
        if (configured.isPresent()) {
            return configured;
        }
        return TimeVaultEras.all().stream().max(Comparator.comparingInt(Era::order));
    }

    public static boolean isForbidden(ItemStack stack) {
        return stack.is(VAULT_FORBIDDEN);
    }
}
