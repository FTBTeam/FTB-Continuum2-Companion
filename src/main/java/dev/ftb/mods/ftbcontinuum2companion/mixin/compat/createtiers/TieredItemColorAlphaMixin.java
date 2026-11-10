package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.createtiers;

import net.minecraft.client.color.item.ItemColors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemColors.class)
public abstract class TieredItemColorAlphaMixin {
    @Inject(method = "getColor", at = @At("RETURN"), cancellable = true)
    private void continuum2$opaqueTierTint(ItemStack stack, int tintIndex, CallbackInfoReturnable<Integer> cir) {
        int color = cir.getReturnValueI();
        if (color == -1 || (color & 0xFF000000) != 0) {
            return;
        }
        if (!"createtiers".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())) {
            return;
        }
        cir.setReturnValue(color | 0xFF000000);
    }
}
