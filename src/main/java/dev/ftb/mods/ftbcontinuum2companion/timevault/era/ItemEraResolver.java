package dev.ftb.mods.ftbcontinuum2companion.timevault.era;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

public final class ItemEraResolver {
    public static final String TAG_NAMESPACE = "ftb";
    public static final String TAG_PREFIX = "era/";
    public static final String FORBIDDEN_TAG_PATH = "vault_forbidden";
    public static final String ALLOWED_TAG_PATH = "vault_allowed";

    public static final TagKey<Item> VAULT_FORBIDDEN =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(TAG_NAMESPACE, FORBIDDEN_TAG_PATH));

    public static final TagKey<Item> VAULT_ALLOWED =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(TAG_NAMESPACE, ALLOWED_TAG_PATH));

    private ItemEraResolver() {}

    public static TagKey<Item> tagFor(Era era) {
        return TagKey.create(
                Registries.ITEM, ResourceLocation.fromNamespaceAndPath(TAG_NAMESPACE, TAG_PREFIX + era.id()));
    }

    public static Optional<Era> resolve(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        Optional<Era> best = bestTagged(TimeVaultEras.all(), stack);
        if (best.isPresent()) {
            return best;
        }
        return fallbackEra();
    }

    public static Optional<Era> bestTagged(List<Era> eras, ItemStack stack) {
        if (isPlainWater(stack)) {
            return eras.stream().min(Comparator.comparingInt(Era::order));
        }
        Era best = null;
        for (Era era : eras) {
            if (stack.is(tagFor(era)) && (best == null || era.order() < best.order())) {
                best = era;
            }
        }
        return Optional.ofNullable(best);
    }

    public static boolean isPlainWater(ItemStack stack) {
        if (!stack.is(Items.POTION)) {
            return false;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents != null
                && contents.is(Potions.WATER)
                && contents.customEffects().isEmpty();
    }

    @Nullable
    public static String resolveId(ItemStack stack) {
        return resolve(stack).map(Era::id).orElse(null);
    }

    public static Optional<Era> fallbackEra() {
        return fallback(TimeVaultEras.all());
    }

    public static Optional<Era> fallback(List<Era> eras) {
        String configured = CompanionConfig.untaggedItemEra();
        Optional<Era> match =
                eras.stream().filter(era -> era.id().equals(configured)).findFirst();
        if (match.isPresent()) {
            return match;
        }
        return eras.stream().max(Comparator.comparingInt(Era::order));
    }

    public static boolean isForbidden(ItemStack stack) {
        return stack.is(VAULT_FORBIDDEN);
    }

    public static boolean isAllowedContainer(ItemStack stack) {
        return stack.is(VAULT_ALLOWED) && !stack.is(VAULT_FORBIDDEN);
    }
}
