package dev.ftb.mods.ftbcontinuum2companion.compat.jei;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeinDefinition;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeins;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IIngredientAliasRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@JeiPlugin
public class ContinuumJeiPlugin implements IModPlugin {
    private static final Map<String, List<String>> ITEM_ALIASES = Map.of(
            "modern_industrialization:efab_mk1", List.of("efab", "efab mk1"),
            "modern_industrialization:efab_mk2", List.of("efab", "efab mk2"),
            "modern_industrialization:efab_mk3", List.of("efab", "efab mk3"));

    private static final List<String> ORE_VEIN_CATALYSTS =
            List.of("scannable:scanner", "scannable:common_ores_module", "scannable:rare_ores_module");

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, "jei");
    }

    @Override
    public void registerIngredientAliases(IIngredientAliasRegistration registration) {
        ITEM_ALIASES.forEach((id, aliases) -> {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
            if (item != Items.AIR) {
                registration.addAliases(item, aliases);
            }
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new OreVeinCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (String id : ORE_VEIN_CATALYSTS) {
            BuiltInRegistries.ITEM
                    .getOptional(ResourceLocation.parse(id))
                    .ifPresent(item -> registration.addRecipeCatalyst(new ItemStack(item), OreVeinCategory.TYPE));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return;
        }
        Registry<OreVeinDefinition> registry =
                connection.registryAccess().registry(OreVeins.REGISTRY_KEY).orElse(null);
        if (registry == null) {
            return;
        }
        List<OreVeinRecipe> recipes = new ArrayList<>();
        for (Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition> entry : registry.entrySet()) {
            if (entry.getValue().canGenerate()) {
                recipes.add(OreVeinRecipe.of(entry.getKey().location(), entry.getValue()));
            }
        }
        recipes.sort(Comparator.comparingInt(OreVeinRecipe::lowestTier).thenComparing(OreVeinRecipe::id));
        registration.addRecipes(OreVeinCategory.TYPE, recipes);
    }
}
