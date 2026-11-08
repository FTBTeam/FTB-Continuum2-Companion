package dev.ftb.mods.ftbcontinuum2companion.dino;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Dinosaurs {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, CompanionRegistries.NAMESPACE);

    public static final Supplier<EntityType<GallimimusEntity>> GALLIMIMUS = ENTITY_TYPES.register(
            "gallimimus",
            () -> EntityType.Builder.of(GallimimusEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 2.6F)
                    .eyeHeight(2.5F)
                    .passengerAttachments(1.75F)
                    .clientTrackingRange(10)
                    .build(CompanionRegistries.NAMESPACE + ":gallimimus"));

    public static final DeferredItem<DeferredSpawnEggItem> GALLIMIMUS_SPAWN_EGG = CompanionRegistries.ITEMS.register(
            "gallimimus_spawn_egg",
            () -> new DeferredSpawnEggItem(GALLIMIMUS, 0x50692C, 0xDACFA3, new Item.Properties()));

    public static final DeferredItem<Item> GOLDEN_STEAK = CompanionRegistries.ITEMS.registerSimpleItem(
            "golden_steak",
            new Item.Properties()
                    .food(new FoodProperties.Builder()
                            .nutrition(8)
                            .saturationModifier(1.2F)
                            .build()));

    public static final DeferredItem<BoneWhistleItem> BONE_WHISTLE = CompanionRegistries.ITEMS.register(
            "bone_whistle", () -> new BoneWhistleItem(new Item.Properties().stacksTo(1)));

    private Dinosaurs() {}

    public static void init(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        DinoSounds.init(modBus);
        modBus.addListener(Dinosaurs::createAttributes);
        modBus.addListener(Dinosaurs::registerSpawnPlacements);
        modBus.addListener(Dinosaurs::buildCreativeTabs);
        BoneWhistleCalls.init();
        GallimimusRiderFalls.init();
    }

    private static void createAttributes(EntityAttributeCreationEvent event) {
        event.put(GALLIMIMUS.get(), GallimimusEntity.createAttributes().build());
    }

    private static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(
                GALLIMIMUS.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(GALLIMIMUS_SPAWN_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(GOLDEN_STEAK);
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(BONE_WHISTLE);
        }
    }
}
