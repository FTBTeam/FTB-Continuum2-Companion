package dev.ftb.mods.ftbcontinuum2companion.augment;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import rearth.oritech.block.entity.augmenter.api.Augment;
import rearth.oritech.block.entity.augmenter.api.EffectAugment;
import rearth.oritech.block.entity.augmenter.api.ModifierAugment;
import rearth.oritech.init.recipes.AugmentDataRecipe;
import rearth.oritech.util.SizedIngredient;

public final class AugmentCommands {
    private AugmentCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("augments").then(Commands.literal("check").executes(ctx -> check(ctx.getSource())));
    }

    private static int check(CommandSourceStack source) {
        Map<ResourceLocation, Augment> all = Augments.all();
        Map<String, Integer> kinds = new TreeMap<>();
        Map<String, Integer> stations = new TreeMap<>();
        List<String> problems = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Augment> entry : all.entrySet()) {
            ResourceLocation id = entry.getKey();
            Augment augment = entry.getValue();
            String kind = augment instanceof ModifierAugment
                    ? "modifier"
                    : augment instanceof EffectAugment
                            ? "effect"
                            : augment instanceof ContinuumAugment custom
                                    ? custom.type().id().toString()
                                    : "native custom";
            kinds.merge(kind, 1, Integer::sum);
            if (!augment.id.equals(id)) {
                problems.add(id + ": augment id " + augment.id + " differs from its recipe id");
            }
            AugmentDataRecipe recipe = source.getServer()
                    .getRecipeManager()
                    .byKey(id)
                    .map(RecipeHolder::value)
                    .filter(AugmentDataRecipe.class::isInstance)
                    .map(AugmentDataRecipe.class::cast)
                    .orElse(null);
            if (recipe == null) {
                problems.add(id + ": no recipe");
                continue;
            }
            stations.merge(recipe.getRequiredStation().toString(), 1, Integer::sum);
            if (!BuiltInRegistries.BLOCK.containsKey(recipe.getRequiredStation())) {
                problems.add(id + ": unknown station " + recipe.getRequiredStation());
            }
            for (ResourceLocation requirement : recipe.getRequirements()) {
                if (!all.containsKey(requirement)) {
                    problems.add(id + ": requirement " + requirement + " is not a loaded augment");
                }
            }
            List<SizedIngredient> costs = new ArrayList<>(recipe.getResearchCost());
            costs.addAll(recipe.getApplyCost());
            for (SizedIngredient cost : costs) {
                if (cost.ingredient().isEmpty()) {
                    problems.add(id + ": a cost ingredient resolves to nothing");
                }
            }
        }
        AugmentRules.Snapshot rules = AugmentRules.get();
        for (ResourceLocation retired : rules.retired()) {
            if (retired.getNamespace().equals("oritech") && isRemoved(retired) && all.containsKey(retired)) {
                problems.add(retired + ": removed definition is still loaded");
            }
        }
        rules.upgrades().forEach((upgrade, base) -> {
            if (!all.containsKey(upgrade) || !all.containsKey(base)) {
                problems.add("upgrade rule " + upgrade + " -> " + base + " names an unloaded augment");
            }
        });
        rules.requiresAny()
                .forEach((id, options) -> options.forEach(option -> {
                    if (!all.containsKey(option)) {
                        problems.add("any-of rule for " + id + " names unloaded " + option);
                    }
                }));
        String summary = "[augments] " + all.size() + " loaded, kinds " + kinds + ", stations " + stations + ", rules v"
                + rules.version() + ", " + problems.size() + " problem(s)";
        source.sendSuccess(() -> Component.literal(summary), false);
        for (String problem : problems) {
            source.sendSuccess(() -> Component.literal("[augments] " + problem), false);
        }
        return problems.isEmpty() ? 1 : 0;
    }

    private static boolean isRemoved(ResourceLocation id) {
        return switch (id.getPath()) {
            case "augment/attackdamage",
                    "augment/superattackdamage",
                    "augment/armor",
                    "augment/betterarmor",
                    "augment/ultimatearmor",
                    "augment/hpboostultra",
                    "augment/hpboostultimate",
                    "augment/dwarf",
                    "augment/giant",
                    "augment/flight",
                    "augment/portal" -> true;
            default -> false;
        };
    }
}
