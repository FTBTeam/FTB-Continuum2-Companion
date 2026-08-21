package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.gtceu;

import dev.ftb.mods.ftbcontinuum2companion.compat.gtceu.GtEnderLinkGuard;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.gregtechceu.gtceu.common.cover.ender.AbstractEnderLinkCover$VirtualEntryWidget",
    remap = false)
public abstract class EnderLinkVirtualEntryWidgetMixin {
    @Inject(method = "initWidgets", at = @At("HEAD"), cancellable = true)
    private void continuum2$guardMissingVirtualEntry(CallbackInfo ci) {
        if (!GtEnderLinkGuard.hasVirtualEntry(this)) {
            ci.cancel();
        }
    }
}
