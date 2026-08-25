package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.materials.MaterialBuilder;
import aztech.modern_industrialization.materials.MaterialRegistry;

import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.ContinuumMaterials;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MaterialRegistry.class, remap = false)
public abstract class MaterialRegistryMixin {
    @Inject(method = "addMaterial", at = @At("HEAD"), require = 1)
    private static void continuum2$modifyMaterial(MaterialBuilder builder, CallbackInfoReturnable<?> cir) {
        ContinuumMaterials.modify(builder);
    }
}
