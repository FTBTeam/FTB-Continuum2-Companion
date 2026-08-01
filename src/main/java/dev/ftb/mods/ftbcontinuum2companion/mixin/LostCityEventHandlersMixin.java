package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.LostCitiesLocks;

import net.neoforged.neoforge.event.tick.LevelTickEvent;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "mcjty.lostcities.setup.ForgeEventHandlers", remap = false)
public abstract class LostCityEventHandlersMixin {
    @WrapMethod(method = "onWorldTick", remap = false)
    private void continuum2$serializeTodoExecution(LevelTickEvent.Post event, Operation<Void> original) {
        if (!CompanionConfig.serializeLostCitiesGeneration()) {
            original.call(event);
            return;
        }
        LostCitiesLocks.GENERATION.lock();
        try {
            original.call(event);
        } finally {
            LostCitiesLocks.GENERATION.unlock();
        }
    }
}
