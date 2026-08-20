package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.jade;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.ChampionsHud;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "snownee.jade.overlay.OverlayRenderer", remap = false)
public abstract class OverlayRendererMixin {
    @Inject(method = "shouldShow()Z", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void continuum2$hideForChampions(CallbackInfoReturnable<Boolean> cir) {
        if (CompanionConfig.hideJadeForChampions() && ChampionsHud.isShowingBar()) {
            cir.setReturnValue(false);
        }
    }
}
