package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nautec;

import com.breakinblocks.nautec.transfer.StacksResourceHandler;
import com.breakinblocks.nautec.transfer.fluid.FluidResource;
import com.breakinblocks.nautec.transfer.resource.Resource;
import dev.ftb.mods.ftbcontinuum2companion.compat.CrossEraFluids;
import dev.ftb.mods.ftbcontinuum2companion.compat.nautec.CrossEraFluidStore;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = StacksResourceHandler.class, remap = false)
public abstract class StacksResourceHandlerMixin {
    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
    private void continuum2$crossEraFluidsOnly(int index, Resource resource, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof CrossEraFluidStore store
                && store.continuum2$crossEra()
                && resource instanceof FluidResource fluid
                && !fluid.isEmpty()
                && !CrossEraFluids.allowed(fluid.getFluid())) {
            cir.setReturnValue(false);
        }
    }
}
