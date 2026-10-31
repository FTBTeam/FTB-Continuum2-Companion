package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.MultiblockHighlightShaders;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererHighlightMixin {
    @Inject(
            method = "renderLevel",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
                            shift = At.Shift.AFTER))
    private void continuum2$replayMultiblockHighlight(CallbackInfo ci) {
        MultiblockHighlightShaders.replay();
    }
}
