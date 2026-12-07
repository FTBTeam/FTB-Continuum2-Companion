package dev.ftb.mods.ftbcontinuum2companion.paradox;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.LinkedHashMap;
import java.util.Map;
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

    public static final Map<String, DeferredItem<Item>> MATTER_CAPSULES = matterCapsules(Map.of(
            "earth", Rarity.COMMON,
            "organic", Rarity.COMMON,
            "metallic", Rarity.UNCOMMON,
            "living", Rarity.UNCOMMON,
            "nether", Rarity.RARE,
            "precious", Rarity.RARE,
            "ender", Rarity.EPIC,
            "quantum", Rarity.EPIC));

    private ParadoxItems() {}

    private static Map<String, DeferredItem<Item>> matterCapsules(Map<String, Rarity> types) {
        Map<String, DeferredItem<Item>> capsules = new LinkedHashMap<>();
        types.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> capsules.put(
                        entry.getKey(),
                        CompanionRegistries.ITEMS.registerSimpleItem(
                                entry.getKey() + "_matter_capsule", new Item.Properties().rarity(entry.getValue()))));
        return capsules;
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(ParadoxItems::buildCreativeTabs);
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(PARADOX_MATTER_CAPSULE);
            MATTER_CAPSULES.values().forEach(event::accept);
        }
    }
}
