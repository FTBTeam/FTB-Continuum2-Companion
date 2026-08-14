package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.rftoolsstorage;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;

import mcjty.rftoolsbase.api.storage.IStorageScanner;
import mcjty.rftoolsstorage.modules.scanner.items.StorageControlScreenModule;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = StorageControlScreenModule.class, remap = false)
public abstract class StorageControlScreenModuleMixin {
    @Inject(method = "getStorageScanner", at = @At("HEAD"), cancellable = true)
    private static void continuum2$blockCrossEraScanner(Level level, ResourceKey<Level> dimension, BlockPos pos,
                                                        CallbackInfoReturnable<IStorageScanner> cir) {
        if (CompanionConfig.rftoolsStorageEraGate() && EraChecks.crossesEras(level, dimension)) {
            cir.setReturnValue(null);
        }
    }
}
