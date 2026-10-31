package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import dev.ftb.mods.ftbcontinuum2companion.compat.create.KineticTiers;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.KineticNetwork", remap = false)
public abstract class KineticNetworkCouplerCapMixin {
    @Shadow
    public Map<Object, Float> members;

    @Inject(method = "calculateCapacity", at = @At("RETURN"), cancellable = true)
    private void continuum2$capUntieredCoupler(CallbackInfoReturnable<Float> cir) {
        float capacity = cir.getReturnValue();
        Float cap = KineticTiers.couplerCap(members, capacity);
        if (cap != null && cap < capacity) {
            cir.setReturnValue(cap);
        }
    }
}
