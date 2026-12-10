package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.mbtool;

import dev.ftb.mods.ftbcontinuum2companion.compat.mbtool.MbtoolPreviewFacing;
import igentuman.mbtool.client.render.PreviewRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PreviewRenderer.class, remap = false)
public abstract class PreviewRendererRotationMixin {
    @Shadow
    private static int rotation;

    @Inject(method = "rebuildMesh", at = @At("HEAD"), require = 0)
    private static void continuum2$beginRebuild(CallbackInfo ci) {
        MbtoolPreviewFacing.setRotation(rotation);
    }

    @Inject(method = "rebuildMesh", at = @At("RETURN"), require = 0)
    private static void continuum2$endRebuild(CallbackInfo ci) {
        MbtoolPreviewFacing.setRotation(0);
    }
}
