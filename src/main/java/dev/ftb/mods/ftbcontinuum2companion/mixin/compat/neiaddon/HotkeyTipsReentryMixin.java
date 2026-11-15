package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.neiaddon;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Optional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "neiaddon.HotkeyTips", remap = false)
public class HotkeyTipsReentryMixin {
    @Unique
    private static boolean continuum2$lookingUp;

    @WrapOperation(
            method = "onTooltip",
            at = @At(value = "INVOKE", target = "Lneiaddon/HotkeyTips;hoveredInList()Ljava/util/Optional;"))
    private static Optional<?> continuum2$noReentry(Operation<Optional<?>> original) {
        if (continuum2$lookingUp) {
            return Optional.empty();
        }
        continuum2$lookingUp = true;
        try {
            return original.call();
        } finally {
            continuum2$lookingUp = false;
        }
    }
}
