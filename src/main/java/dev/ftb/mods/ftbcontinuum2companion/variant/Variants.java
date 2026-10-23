package dev.ftb.mods.ftbcontinuum2companion.variant;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

public final class Variants {
    public static final Supplier<EntityType<MultidimensionalVariant>> MULTIDIMENSIONAL_VARIANT =
            CompanionRegistries.ENTITY_TYPES.register(
                    "multidimensional_variant",
                    () -> EntityType.Builder.of(MultidimensionalVariant::new, MobCategory.MISC)
                            .sized(0.6F, 1.8F)
                            .eyeHeight(1.62F)
                            .clientTrackingRange(10)
                            .noSave()
                            .build(CompanionRegistries.NAMESPACE + ":multidimensional_variant"));

    private Variants() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(Variants::createAttributes);
        if (ModList.get().isLoaded("ftbeconomy")) {
            VariantCalls.init(modBus);
        }
    }

    private static void createAttributes(EntityAttributeCreationEvent event) {
        event.put(
                MULTIDIMENSIONAL_VARIANT.get(),
                MultidimensionalVariant.createAttributes().build());
    }
}
