package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nuclearcraft;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.compat.nuclearcraft.FissionCooling;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "igentuman.nc.block_entity.fission.FissionReactorControllerBE", remap = false)
public abstract class FissionRedstoneCoolantMixin {
    @WrapOperation(
            method = "ensureTankValidators",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ligentuman/nc/setup/ModEntries;fluidOf(Ljava/lang/String;)Lnet/minecraft/world/level/material/Fluid;"),
            require = 1)
    private Fluid continuum2$miRedstoneCoolant(String name, Operation<Fluid> original) {
        Fluid fluid = original.call(name);
        return "redstone".equals(name) ? FissionCooling.redstoneCoolant(fluid) : fluid;
    }
}
