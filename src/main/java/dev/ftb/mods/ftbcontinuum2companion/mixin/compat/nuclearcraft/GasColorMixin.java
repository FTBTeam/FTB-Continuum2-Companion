package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nuclearcraft;

import com.llamalad7.mixinextras.sugar.Local;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "igentuman.nc.setup.ModEntries", remap = false)
public abstract class GasColorMixin {
    @Unique
    private static final Map<String, Integer> CONTINUUM2$COLORS = Map.of(
            "carbon", 0xFF262626,
            "carbon_dioxide", 0xFFC8D6DE,
            "carbon_monoxide", 0xFFE0C860);

    @ModifyVariable(method = "gas(Ljava/lang/String;II)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 1)
    private static int continuum2$visibleCarbonGases(int color, @Local(argsOnly = true) String name) {
        return CONTINUUM2$COLORS.getOrDefault(name, color);
    }
}
