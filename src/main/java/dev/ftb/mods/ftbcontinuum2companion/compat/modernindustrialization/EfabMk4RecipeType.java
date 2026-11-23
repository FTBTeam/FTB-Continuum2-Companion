package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import aztech.modern_industrialization.machines.recipe.MachineRecipeType;
import aztech.modern_industrialization.machines.recipe.ProxyableMachineRecipeType;
import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class EfabMk4RecipeType extends ProxyableMachineRecipeType {
    public static final int SPEEDUP = 4;

    private static final Logger LOGGER = LoggerFactory.getLogger(EfabMk4RecipeType.class);
    private static final Set<MachineRecipe> PROXIES =
            Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));

    private final Supplier<List<MachineRecipeType>> sources;

    public EfabMk4RecipeType(ResourceLocation id, Supplier<List<MachineRecipeType>> sources) {
        super(id);
        this.sources = sources;
    }

    public static boolean isProxy(MachineRecipe recipe) {
        return PROXIES.contains(recipe);
    }

    @Override
    protected void fillRecipeList(Level level, List<RecipeHolder<MachineRecipe>> recipes) {
        recipes.addAll(getManagerRecipes(level));
        DynamicOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        for (MachineRecipeType source : sources.get()) {
            for (RecipeHolder<MachineRecipe> holder : level.getRecipeManager().getAllRecipesFor(source)) {
                copy(source, holder, ops).ifPresent(recipes::add);
            }
        }
    }

    private Optional<RecipeHolder<MachineRecipe>> copy(
            MachineRecipeType source, RecipeHolder<MachineRecipe> holder, DynamicOps<JsonElement> ops) {
        Optional<MachineRecipe> copy = source.codec()
                .codec()
                .encodeStart(ops, holder.value())
                .flatMap(json -> codec().codec().parse(ops, json))
                .resultOrPartial(error -> LOGGER.warn("[efab_mk4] could not copy {}: {}", holder.id(), error));
        return copy.map(recipe -> {
            recipe.duration = Math.max(1, recipe.duration / SPEEDUP);
            PROXIES.add(recipe);
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                    holder.id().getNamespace(), "/" + holder.id().getPath() + "_efab_mk4");
            return new RecipeHolder<>(id, recipe);
        });
    }
}
