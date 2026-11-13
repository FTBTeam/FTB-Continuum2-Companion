package dev.ftb.mods.ftbcontinuum2companion.explore;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;

public final class ExplorerMaps {
    public static final DeferredItem<ExplorerMapItem> DEEP_CAVE_MAP = register("deep_cave_map", "deep_cave");
    public static final DeferredItem<ExplorerMapItem> ANCIENT_CITY_MAP = register("ancient_city_map", "ancient_city");

    private ExplorerMaps() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ExplorerMaps::buildCreativeTabs);
    }

    private static DeferredItem<ExplorerMapItem> register(String id, String structure) {
        TagKey<Structure> tag = TagKey.create(
                Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("continuum2", "explorer_map/" + structure));
        return CompanionRegistries.ITEMS.register(
                id, () -> new ExplorerMapItem(tag, id, new Item.Properties().stacksTo(16)));
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(DEEP_CAVE_MAP);
            event.accept(ANCIENT_CITY_MAP);
        }
    }
}
