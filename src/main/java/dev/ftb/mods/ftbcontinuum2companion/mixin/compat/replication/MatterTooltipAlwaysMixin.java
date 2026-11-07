package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.replication;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.buuz135.replication.client.ClientEvents", remap = false)
public abstract class MatterTooltipAlwaysMixin {
    @WrapOperation(
            method = "lambda$init$2(Lnet/neoforged/neoforge/client/event/RenderTooltipEvent$GatherComponents;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;hasShiftDown()Z"),
            require = 1)
    private static boolean continuum2$alwaysShowMatter(Operation<Boolean> original) {
        return true;
    }
}
