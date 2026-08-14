package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.me.storage.NetworkStorage;

import dev.ftb.mods.ftbcontinuum2companion.compat.ae2.AeEraGate;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = NetworkStorage.class, remap = false)
public abstract class NetworkStorageMixin {
    @Inject(method = "insert", at = @At("HEAD"), cancellable = true)
    private void continuum2$gateInsert(AEKey what, long amount, Actionable mode, IActionSource source,
                                       CallbackInfoReturnable<Long> cir) {
        if (AeEraGate.blockTransfer(what, source)) {
            cir.setReturnValue(0L);
        }
    }

    @Inject(method = "extract", at = @At("HEAD"), cancellable = true)
    private void continuum2$gateExtract(AEKey what, long amount, Actionable mode, IActionSource source,
                                        CallbackInfoReturnable<Long> cir) {
        if (AeEraGate.blockTransfer(what, source)) {
            cir.setReturnValue(0L);
        }
    }
}
