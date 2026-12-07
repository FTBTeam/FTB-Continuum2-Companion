package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.createtiers;

import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.createtiers.client.TieredGearboxVisual", remap = false)
public abstract class TieredGearboxVisualDirectionMixin {
    @Inject(method = "getDirectionalSpeed", at = @At("HEAD"), cancellable = true)
    private static void continuum2$faceSpeedLikeGearbox(
            float speed, Direction sourceFacing, Direction direction, CallbackInfoReturnable<Float> cir) {
        if (speed != 0.0f && sourceFacing != null) {
            if (sourceFacing.getAxis() == direction.getAxis()) {
                speed *= sourceFacing == direction ? 1.0f : -1.0f;
            } else if (sourceFacing.getAxisDirection() == direction.getAxisDirection()) {
                speed *= -1.0f;
            }
        }
        cir.setReturnValue(speed);
    }
}
