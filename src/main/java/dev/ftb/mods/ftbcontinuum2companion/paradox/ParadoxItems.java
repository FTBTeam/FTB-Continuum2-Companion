package dev.ftb.mods.ftbcontinuum2companion.paradox;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;

public final class ParadoxItems {
    public static final TagKey<Item> PARADOX_MATTER_SOURCES = TagKey.create(
            Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, "paradox_matter_sources"));

    public static final DeferredItem<Item> PARADOX_MATTER_CAPSULE = CompanionRegistries.ITEMS.registerSimpleItem(
            "paradox_matter_capsule", new Item.Properties().rarity(Rarity.EPIC));

    private ParadoxItems() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ParadoxItems::buildCreativeTabs);
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(PARADOX_MATTER_CAPSULE);
        }
    }
}
