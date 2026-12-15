package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.createtiers;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.createtiers.client.TierUpgradeItemTintPolicy", remap = false)
public abstract class TierUpgradeTintAlphaMixin {
    @ModifyReturnValue(method = "color", at = @At("RETURN"))
    private static int continuum2$opaqueTierTint(int color) {
        if (color == -1 || (color & 0xFF000000) != 0) {
            return color;
        }
        return color | 0xFF000000;
    }
}
