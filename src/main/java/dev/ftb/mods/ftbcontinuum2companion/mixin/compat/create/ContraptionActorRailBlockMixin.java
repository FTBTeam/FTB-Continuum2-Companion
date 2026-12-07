package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import dev.ftb.mods.ftbcontinuum2companion.compat.create.ContraptionLoad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AbstractContraptionEntity.class, remap = false)
public abstract class ContraptionActorRailBlockMixin {
    @Inject(method = "isActorActive", at = @At("HEAD"), cancellable = true)
    private void continuum2$blockToolsOnCartsAndTrains(
            MovementContext context, MovementBehaviour actor, CallbackInfoReturnable<Boolean> cir) {
        if (ContraptionLoad.blockedOnRails((AbstractContraptionEntity) (Object) this, actor)) {
            cir.setReturnValue(false);
        }
    }
}
