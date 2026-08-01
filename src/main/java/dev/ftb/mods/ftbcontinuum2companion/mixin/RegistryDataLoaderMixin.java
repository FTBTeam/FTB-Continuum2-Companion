package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.google.gson.JsonElement;
import com.mojang.serialization.Decoder;

import dev.ftb.mods.ftbcontinuum2companion.worldgen.WorldgenRescue;

import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderMixin {
    @SuppressWarnings("unchecked")
    @Inject(method = "loadElementFromResource", at = @At("RETURN"))
    private static <E> void continuum2$stubConditionSkippedFeatures(WritableRegistry<E> registry, Decoder<E> codec, RegistryOps<JsonElement> ops,
                                                                    ResourceKey<E> resourceKey, Resource resource, RegistrationInfo registrationInfo,
                                                                    CallbackInfo ci) {
        if (registry.containsKey(resourceKey) || !dev.ftb.mods.ftbcontinuum2companion.CompanionConfig.stubConditionDisabledFeatures()) {
            return;
        }
        Object stub = WorldgenRescue.stubFor(registry.key());
        if (stub != null) {
            registry.register(resourceKey, (E) stub, registrationInfo);
            WorldgenRescue.LOGGER.info("Replaced condition-disabled entry {} with a no-op stub", resourceKey.location());
        }
    }
}
