package dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class OreVeins {
    public static final ResourceKey<Registry<OreVeinDefinition>> REGISTRY_KEY = ResourceKey.createRegistryKey(
            ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, "ore_vein"));

    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, CompanionRegistries.NAMESPACE);

    public static final DeferredHolder<Feature<?>, OreVeinFeature> ORE_VEINS =
            FEATURES.register("ore_veins", () -> new OreVeinFeature(NoneFeatureConfiguration.CODEC));

    private OreVeins() {}

    public static void init(IEventBus modBus) {
        FEATURES.register(modBus);
        modBus.addListener((DataPackRegistryEvent.NewRegistry event) ->
                event.dataPackRegistry(REGISTRY_KEY, OreVeinDefinition.CODEC, OreVeinDefinition.CODEC));
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> OreVeinFeature.reset());
    }
}
