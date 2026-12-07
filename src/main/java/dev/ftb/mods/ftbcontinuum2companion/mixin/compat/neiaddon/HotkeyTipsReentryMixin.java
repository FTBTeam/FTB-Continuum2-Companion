package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.neiaddon;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.compat.neiaddon.TooltipLookupGuard;
import java.util.Optional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "neiaddon.HotkeyTips", remap = false)
public class HotkeyTipsReentryMixin {
    @WrapOperation(
            method = "onTooltip",
            at = @At(value = "INVOKE", target = "Lneiaddon/HotkeyTips;hoveredInList()Ljava/util/Optional;"))
    private static Optional<?> continuum2$noReentry(Operation<Optional<?>> original) {
        return TooltipLookupGuard.lookup(original::call);
    }
}
