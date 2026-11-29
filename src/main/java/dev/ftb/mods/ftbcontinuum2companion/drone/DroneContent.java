package dev.ftb.mods.ftbcontinuum2companion.drone;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class DroneContent {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, CompanionRegistries.NAMESPACE);
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, CompanionRegistries.NAMESPACE);

    public static final Supplier<EntityType<SentinelEntity>> SENTINEL = ENTITY_TYPES.register(
            "sentinel",
            () -> EntityType.Builder.of(SentinelEntity::new, MobCategory.MISC)
                    .sized(0.9F, 0.7F)
                    .eyeHeight(0.45F)
                    .clientTrackingRange(10)
                    .build(CompanionRegistries.NAMESPACE + ":sentinel"));
    public static final Supplier<EntityType<SaboteurEntity>> SABOTEUR = ENTITY_TYPES.register(
            "saboteur",
            () -> EntityType.Builder.of(SaboteurEntity::new, MobCategory.MISC)
                    .sized(0.45F, 0.45F)
                    .eyeHeight(0.25F)
                    .clientTrackingRange(10)
                    .build(CompanionRegistries.NAMESPACE + ":saboteur"));
    public static final Supplier<EntityType<ParasiteEntity>> PARASITE = ENTITY_TYPES.register(
            "parasite",
            () -> EntityType.Builder.of(ParasiteEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.3F)
                    .eyeHeight(0.15F)
                    .clientTrackingRange(10)
                    .build(CompanionRegistries.NAMESPACE + ":parasite"));

    public static final DeferredItem<DeferredSpawnEggItem> SENTINEL_EGG = CompanionRegistries.ITEMS.register(
            "sentinel_spawn_egg", () -> new DeferredSpawnEggItem(SENTINEL, 0x2A2D33, 0xFF3B2B, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> SABOTEUR_EGG = CompanionRegistries.ITEMS.register(
            "saboteur_spawn_egg", () -> new DeferredSpawnEggItem(SABOTEUR, 0x3B4048, 0xFFA62B, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> PARASITE_EGG = CompanionRegistries.ITEMS.register(
            "parasite_spawn_egg", () -> new DeferredSpawnEggItem(PARASITE, 0x5A616B, 0x5CFF6E, new Item.Properties()));

    public static final DeferredItem<Item> HACKING_MODULE = CompanionRegistries.ITEMS.register(
            "hacking_overdrive_module", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> DRONE_SCRAP = CompanionRegistries.ITEMS.registerSimpleItem("drone_scrap");

    public static final DeferredItem<DroneItem> SENTINEL_ITEM = CompanionRegistries.ITEMS.register(
            "sentinel", () -> new DroneItem(SENTINEL, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<DroneItem> SABOTEUR_ITEM = CompanionRegistries.ITEMS.register(
            "saboteur", () -> new DroneItem(SABOTEUR, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<DroneItem> PARASITE_ITEM = CompanionRegistries.ITEMS.register(
            "parasite", () -> new DroneItem(PARASITE, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BrokenDroneItem> BROKEN_SENTINEL = CompanionRegistries.ITEMS.register(
            "broken_sentinel", () -> new BrokenDroneItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BrokenDroneItem> BROKEN_SABOTEUR = CompanionRegistries.ITEMS.register(
            "broken_saboteur", () -> new BrokenDroneItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BrokenDroneItem> BROKEN_PARASITE = CompanionRegistries.ITEMS.register(
            "broken_parasite", () -> new BrokenDroneItem(new Item.Properties().stacksTo(1)));

    public static final List<String> SABOTEUR_MODULES = List.of("energy", "speed", "output", "voltage");
    public static final List<String> PARASITE_MODULES = List.of("breeding", "healing", "replanting", "defense");
    public static final Map<String, DeferredItem<DroneModuleItem>> MODULES = new HashMap<>();

    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> SOUND_EVENTS = new HashMap<>();

    static {
        for (String m : SABOTEUR_MODULES) {
            MODULES.put(
                    m,
                    CompanionRegistries.ITEMS.register(
                            "drone_module_" + m, () -> new DroneModuleItem(m, new Item.Properties().stacksTo(16))));
        }
        for (String m : PARASITE_MODULES) {
            MODULES.put(
                    m,
                    CompanionRegistries.ITEMS.register(
                            "drone_module_" + m, () -> new DroneModuleItem(m, new Item.Properties().stacksTo(16))));
        }
        for (String drone : List.of("sentinel", "saboteur", "parasite")) {
            for (String event : List.of("ambient", "hurt", "death", "attach")) {
                String name = drone + "." + event;
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, name);
                SOUND_EVENTS.put(name, SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id)));
            }
        }
    }

    private DroneContent() {}

    public static SoundEvent sound(String drone, String event) {
        return SOUND_EVENTS.get(drone + "." + event).get();
    }

    static void init(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener(DroneContent::createAttributes);
        modBus.addListener(DroneContent::buildCreativeTabs);
    }

    private static void createAttributes(EntityAttributeCreationEvent event) {
        event.put(SENTINEL.get(), SentinelEntity.createAttributes().build());
        event.put(SABOTEUR.get(), SaboteurEntity.createAttributes().build());
        event.put(PARASITE.get(), ParasiteEntity.createAttributes().build());
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(SENTINEL_EGG);
            event.accept(SABOTEUR_EGG);
            event.accept(PARASITE_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(SENTINEL_ITEM);
            event.accept(SABOTEUR_ITEM);
            event.accept(PARASITE_ITEM);
            event.accept(HACKING_MODULE);
            SABOTEUR_MODULES.forEach(m -> event.accept(MODULES.get(m)));
            PARASITE_MODULES.forEach(m -> event.accept(MODULES.get(m)));
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(DRONE_SCRAP);
            event.accept(BROKEN_SENTINEL);
            event.accept(BROKEN_SABOTEUR);
            event.accept(BROKEN_PARASITE);
        }
    }
}
