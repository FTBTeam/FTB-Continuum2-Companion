package dev.ftb.mods.ftbcontinuum2companion.compat.jei;

import java.util.List;
import java.util.Map;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IIngredientAliasRegistration;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

@JeiPlugin
public class ContinuumJeiPlugin implements IModPlugin {
    private static final Map<String, List<String>> ITEM_ALIASES = Map.of(
        "modern_industrialization:efab_mk1", List.of("efab", "efab mk1"),
        "modern_industrialization:efab_mk2", List.of("efab", "efab mk2"),
        "modern_industrialization:efab_mk3", List.of("efab", "efab mk3")
    );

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
}
