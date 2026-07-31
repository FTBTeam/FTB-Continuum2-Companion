package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CompanionWorldgen {
    public static final String NAMESPACE = "continuum2";

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, NAMESPACE);

    public static final DeferredHolder<Feature<?>, VolcanoFeature> VOLCANO =
        FEATURES.register("volcano", () -> new VolcanoFeature(VolcanoConfiguration.CODEC));

    private CompanionWorldgen() {
    }

    public static void init(IEventBus modBus) {
        FEATURES.register(modBus);
    }
}
