package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.bucketlib;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Enchantment.class, priority = 2000)
public class BucketLibEnchantmentMixin {
    @Inject(
            method = "bucketLib$isInfinityEnchantment()Z",
            at = @At("HEAD"),
            cancellable = true,
            remap = false,
            require = 0,
            expect = 0)
    private void continuum2$bypassInfinityLookup(CallbackInfoReturnable<Boolean> cir) {
        if (CompanionConfig.bypassBucketLibInfinityLookup()) {
            cir.setReturnValue(false);
        }
    }
}
