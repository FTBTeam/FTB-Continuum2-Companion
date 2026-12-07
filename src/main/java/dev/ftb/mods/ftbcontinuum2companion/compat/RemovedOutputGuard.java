package dev.ftb.mods.ftbcontinuum2companion.compat;

import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RemovedOutputGuard {
    private static final Logger LOGGER = LoggerFactory.getLogger(RemovedOutputGuard.class);
    private static final TagKey<Item> REMOVED =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("ftb", "removed"));
    private static final TagKey<Item> HIDDEN =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "hidden_from_recipe_viewers"));

    private RemovedOutputGuard() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, event -> apply(event.getServer()));
        NeoForge.EVENT_BUS.addListener(TagsUpdatedEvent.class, event -> {
            if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) return;
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null && server.isReady()) apply(server);
        });
    }

    private static void apply(MinecraftServer server) {
        RecipeManager manager = server.getRecipeManager();
        RegistryAccess registries = server.registryAccess();
        List<RecipeHolder<?>> kept = new ArrayList<>();
        TreeMap<String, String> dropped = new TreeMap<>();
        TreeMap<String, String> hidden = new TreeMap<>();
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            String removedOutput = null;
            String hiddenOutput = null;
            for (ItemStack stack : outputs(holder.value(), registries)) {
                if (stack.isEmpty()) continue;
                if (stack.is(REMOVED)) removedOutput = id(stack);
                else if (stack.is(HIDDEN)) hiddenOutput = id(stack);
            }
            String removedInput = removedOutput == null ? removedInput(holder.value()) : null;
            if (removedOutput != null) dropped.put(holder.id().toString(), removedOutput);
            else if (removedInput != null) dropped.put(holder.id().toString(), "uses " + removedInput);
            else {
                kept.add(holder);
                if (hiddenOutput != null) hidden.put(holder.id().toString(), hiddenOutput);
            }
        }
        if (!dropped.isEmpty()) {
            manager.replaceRecipes(kept);
            LOGGER.warn(
                    "[continuum2] dropped {} recipe(s) making or needing removed items; fix them where they are added: {}",
                    dropped.size(),
                    dropped);
        }
        if (!hidden.isEmpty())
            LOGGER.info(
                    "[continuum2] {} recipe(s) make hidden items ({} distinct): {}",
                    hidden.size(),
                    new TreeSet<>(hidden.values()).size(),
                    hidden);
    }

    private static List<ItemStack> outputs(Recipe<?> recipe, RegistryAccess registries) {
        List<ItemStack> result = new ArrayList<>();
        if (recipe instanceof MachineRecipe machine) {
            for (MachineRecipe.ItemOutput output : machine.itemOutputs) result.add(output.getStack());
            return result;
        }
        try {
            result.add(recipe.getResultItem(registries));
        } catch (RuntimeException ignored) {
        }
        return result;
    }

    private static String removedInput(Recipe<?> recipe) {
        List<Ingredient> ingredients;
        try {
            ingredients = recipe.getIngredients();
        } catch (RuntimeException exception) {
            return null;
        }
        for (Ingredient ingredient : ingredients) {
            if (ingredient.isEmpty()) continue;
            ItemStack[] options = ingredient.getItems();
            if (options.length == 0) continue;
            boolean onlyRemoved = true;
            for (ItemStack option : options) {
                if (!option.is(REMOVED)) {
                    onlyRemoved = false;
                    break;
                }
            }
            if (onlyRemoved) return id(options[0]);
        }
        return null;
    }

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
