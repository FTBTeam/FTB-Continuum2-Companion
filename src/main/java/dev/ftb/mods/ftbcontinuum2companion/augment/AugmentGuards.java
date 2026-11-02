package dev.ftb.mods.ftbcontinuum2companion.augment;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import rearth.oritech.block.entity.augmenter.AugmentApplicationEntity;
import rearth.oritech.block.entity.augmenter.api.Augment;
import rearth.oritech.init.recipes.AugmentDataRecipe;
import rearth.oritech.util.SizedIngredient;

public final class AugmentGuards {
    private AugmentGuards() {}

    private static Optional<AugmentDataRecipe> recipe(AugmentApplicationEntity machine, ResourceLocation id) {
        if (machine.getLevel() == null) {
            return Optional.empty();
        }
        return machine.getLevel()
                .getRecipeManager()
                .byKey(id)
                .map(RecipeHolder::value)
                .filter(AugmentDataRecipe.class::isInstance)
                .map(AugmentDataRecipe.class::cast);
    }

    private static boolean deny(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("continuum2.augment.denied." + key, args), false);
        return false;
    }

    public static boolean canResearch(
            AugmentApplicationEntity machine, ResourceLocation id, boolean creative, Player player) {
        Optional<AugmentDataRecipe> found = recipe(machine, id);
        if (found.isEmpty() || Augments.byId(id) == null) {
            return false;
        }
        AugmentDataRecipe recipe = found.get();
        AugmentRules.Snapshot rules = AugmentRules.get();
        if (machine.researchedAugments.contains(id)) {
            return false;
        }
        boolean researching = machine.availableStations.values().stream()
                .filter(Objects::nonNull)
                .anyMatch(station -> station.working && id.equals(station.selectedResearch));
        if (researching) {
            return false;
        }
        List<ResourceLocation> missing = new ArrayList<>();
        for (ResourceLocation requirement : recipe.getRequirements()) {
            if (!machine.researchedAugments.contains(requirement)) {
                missing.add(requirement);
            }
        }
        if (!missing.isEmpty()) {
            return deny(player, "requirements", Augments.names(missing));
        }
        List<ResourceLocation> anyOf = rules.requiresAny().get(id);
        if (anyOf != null && !anyOf.isEmpty() && anyOf.stream().noneMatch(machine.researchedAugments::contains)) {
            return deny(player, "requires_any", Augments.names(anyOf));
        }
        boolean stationFree = machine.availableStations.values().stream()
                .filter(Objects::nonNull)
                .anyMatch(station -> !station.working
                        && BuiltInRegistries.BLOCK.getKey(station.type).equals(recipe.getRequiredStation()));
        if (!stationFree) {
            return deny(
                    player,
                    "station",
                    BuiltInRegistries.BLOCK.get(recipe.getRequiredStation()).getName());
        }
        if (creative) {
            return true;
        }
        if (machine.getEnergyStorage(null).getAmount() < recipe.getRfCost()) {
            return deny(player, "energy", recipe.getRfCost());
        }
        if (!hasCost(machine, player, recipe.getResearchCost())) {
            return deny(player, "materials");
        }
        return true;
    }

    public static boolean canInstall(AugmentApplicationEntity machine, ResourceLocation id, Player player) {
        Optional<AugmentDataRecipe> found = recipe(machine, id);
        if (found.isEmpty() || Augments.byId(id) == null) {
            return false;
        }
        AugmentRules.Snapshot rules = AugmentRules.get();
        if (!machine.researchedAugments.contains(id) || Augments.isInstalled(player, id)) {
            return false;
        }
        ResourceLocation predecessor = rules.upgrades().get(id);
        if (predecessor != null && !Augments.isInstalled(player, predecessor)) {
            return deny(player, "upgrade", Augments.name(predecessor));
        }
        Optional<List<ResourceLocation>> group = AugmentRules.exclusiveInstalledGroup(id);
        if (group.isPresent()) {
            List<ResourceLocation> conflicts = group.get().stream()
                    .filter(other -> !other.equals(id) && Augments.isInstalled(player, other))
                    .toList();
            if (!conflicts.isEmpty()) {
                return deny(player, "exclusive", Augments.names(conflicts));
            }
        }
        if (!player.isCreative() && !hasCost(machine, player, found.get().getApplyCost())) {
            return deny(player, "materials");
        }
        return true;
    }

    public static boolean canRemove(ResourceLocation id, Player player) {
        List<ResourceLocation> dependents = AugmentRules.get().upgrades().entrySet().stream()
                .filter(e -> e.getValue().equals(id) && Augments.isInstalled(player, e.getKey()))
                .map(java.util.Map.Entry::getKey)
                .toList();
        if (!dependents.isEmpty()) {
            return deny(player, "dependents", Augments.names(dependents));
        }
        return true;
    }

    public static void enforceEnabledExclusivity(ResourceLocation id, Player player) {
        if (!Augments.isEnabled(player, id)) {
            return;
        }
        AugmentRules.exclusiveEnabledGroup(id).ifPresent(group -> {
            for (ResourceLocation other : group) {
                if (other.equals(id) || !Augments.isEnabled(player, other)) {
                    continue;
                }
                Augment augment = Augments.byId(other);
                if (augment != null) {
                    augment.toggle(player);
                } else {
                    Augments.setState(player, other, Augment.AugmentState.DISABLED);
                }
                player.displayClientMessage(
                        Component.translatable(
                                "continuum2.augment.mode_switched", Augments.name(id), Augments.name(other)),
                        true);
            }
        });
    }

    private static boolean hasCost(AugmentApplicationEntity machine, Player player, List<SizedIngredient> cost) {
        List<ItemStack> pool = new ArrayList<>();
        for (ItemStack stack : machine.inventory.heldStacks) {
            pool.add(stack.copy());
        }
        for (ItemStack stack : player.getInventory().items) {
            pool.add(stack.copy());
        }
        for (SizedIngredient wanted : cost) {
            int missing = wanted.count();
            for (ItemStack stack : pool) {
                if (missing <= 0) {
                    break;
                }
                if (stack.isEmpty() || !wanted.ingredient().test(stack)) {
                    continue;
                }
                int take = Math.min(stack.getCount(), missing);
                stack.shrink(take);
                missing -= take;
            }
            if (missing > 0) {
                return false;
            }
        }
        return true;
    }
}
