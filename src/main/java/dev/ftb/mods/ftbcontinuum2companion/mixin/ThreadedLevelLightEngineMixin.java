package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.WorldgenRescue;

import net.minecraft.server.level.ThreadedLevelLightEngine;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(ThreadedLevelLightEngine.class)
public abstract class ThreadedLevelLightEngineMixin {
    @WrapMethod(method = "runUpdate")
    private void continuum2$surviveCorruptLightData(Operation<Void> original) {
        try {
            original.call();
        } catch (NullPointerException e) {
            if (!CompanionConfig.tolerateCorruptLightData()) {
                throw e;
            }
            WorldgenRescue.logLightDataIssue("batch failure", e);
        }
    }
}
