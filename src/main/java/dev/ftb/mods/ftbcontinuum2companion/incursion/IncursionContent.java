package dev.ftb.mods.ftbcontinuum2companion.incursion;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.incursion.variant.TemporalVariant;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class IncursionContent {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, CompanionRegistries.NAMESPACE);

    public static final Supplier<EntityType<TemporalVariant>> TEMPORAL_VARIANT = ENTITY_TYPES.register(
            "temporal_variant",
            () -> EntityType.Builder.of(TemporalVariant::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(8)
                    .build(CompanionRegistries.NAMESPACE + ":temporal_variant"));

    public static final DeferredItem<DeferredSpawnEggItem> TEMPORAL_VARIANT_EGG = CompanionRegistries.ITEMS.register(
            "temporal_variant_spawn_egg",
            () -> new DeferredSpawnEggItem(TEMPORAL_VARIANT, 0x1F3247, 0x3FB4FF, new Item.Properties()));

    private IncursionContent() {}

    public static void init(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        modBus.addListener(IncursionContent::createAttributes);
        modBus.addListener(IncursionContent::buildCreativeTabs);
        VariantSwarms.init();
    }

    private static void createAttributes(EntityAttributeCreationEvent event) {
        event.put(TEMPORAL_VARIANT.get(), TemporalVariant.createAttributes().build());
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(TEMPORAL_VARIANT_EGG);
        }
    }
}
