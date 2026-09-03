package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.scannable;

import net.neoforged.fml.event.config.ModConfigEvent;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "li.cil.scannable.util.neoforge.ConfigManagerImpl", remap = false)
public class ScannableConfigUnloadMixin {
    @Inject(method = "handleModConfigEvent", at = @At("HEAD"), cancellable = true, require = 0)
    private static void continuum2$skipUnloading(ModConfigEvent event, CallbackInfo ci) {
        if (event instanceof ModConfigEvent.Unloading) {
            ci.cancel();
        }
    }
}
