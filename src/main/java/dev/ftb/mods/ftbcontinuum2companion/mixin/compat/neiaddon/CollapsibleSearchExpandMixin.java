package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.neiaddon;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "neiaddon.CollapsibleItems", remap = false)
public abstract class CollapsibleSearchExpandMixin {
    @Shadow
    private static boolean filterApiFailed;

    @Inject(method = "searchHide", at = @At("HEAD"), cancellable = true)
    private static void continuum2$expandWhileSearching(CallbackInfo ci) {
        filterApiFailed = true;
        ci.cancel();
    }

    @ModifyConstant(method = "onTick", constant = @Constant(intValue = 6))
    private static int continuum2$applyWithoutSettling(int ticks) {
        return 0;
    }
}
