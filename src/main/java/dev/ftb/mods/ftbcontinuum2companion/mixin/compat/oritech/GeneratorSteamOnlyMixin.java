package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.oritech;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rearth.oritech.block.base.entity.UpgradableGeneratorBlockEntity;

@Mixin(value = UpgradableGeneratorBlockEntity.class, remap = false)
public abstract class GeneratorSteamOnlyMixin {
    @Shadow
    public boolean isProducingSteam;

    @Inject(method = "canFitEnergy", at = @At("HEAD"), cancellable = true)
    private void continuum2$steamOnly(CallbackInfoReturnable<Boolean> cir) {
        if (!isProducingSteam) {
            cir.setReturnValue(false);
        }
    }
}
