package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.WorldgenRescue;

import net.minecraft.world.level.lighting.LayerLightSectionStorage;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(LayerLightSectionStorage.class)
public abstract class LayerLightSectionStorageMixin {
    @WrapMethod(method = "getStoredLevel")
    private int continuum2$tolerateMissingSectionOnGet(long levelPos, Operation<Integer> original) {
        try {
            return original.call(levelPos);
        } catch (NullPointerException e) {
            if (!CompanionConfig.tolerateCorruptLightData()) {
                throw e;
            }
            WorldgenRescue.logLightDataIssue("read");
            return 0;
        }
    }

    @WrapMethod(method = "setStoredLevel")
    private void continuum2$tolerateMissingSectionOnSet(long levelPos, int lightLevel, Operation<Void> original) {
        try {
            original.call(levelPos, lightLevel);
        } catch (NullPointerException e) {
            if (!CompanionConfig.tolerateCorruptLightData()) {
                throw e;
            }
            WorldgenRescue.logLightDataIssue("write");
        }
    }
}
