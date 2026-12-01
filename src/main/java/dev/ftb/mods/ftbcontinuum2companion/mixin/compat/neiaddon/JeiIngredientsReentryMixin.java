package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.neiaddon;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.compat.neiaddon.TooltipLookupGuard;
import java.util.Optional;
import mezz.jei.api.runtime.IIngredientListOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "neiaddon.JeiIngredients", remap = false)
public class JeiIngredientsReentryMixin {
    @WrapOperation(
            method = "listedCarrier",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lmezz/jei/api/runtime/IIngredientListOverlay;getIngredientUnderMouse()Ljava/util/Optional;"))
    private static Optional<?> continuum2$noReentry(IIngredientListOverlay overlay, Operation<Optional<?>> original) {
        return TooltipLookupGuard.lookup(() -> original.call(overlay));
    }
}
