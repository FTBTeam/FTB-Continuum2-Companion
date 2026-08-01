package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.LostCitiesLocks;

import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "mcjty.lostcities.worldgen.LostCitySphereFeature", remap = false)
public abstract class LostCitySphereFeatureMixin {
    @WrapMethod(method = "place", remap = false)
    private boolean continuum2$serializeGeneration(FeaturePlaceContext<?> context, Operation<Boolean> original) {
        if (!CompanionConfig.serializeLostCitiesGeneration()) {
            return original.call(context);
        }
        LostCitiesLocks.GENERATION.lock();
        try {
            return original.call(context);
        } finally {
            LostCitiesLocks.GENERATION.unlock();
        }
    }
}
