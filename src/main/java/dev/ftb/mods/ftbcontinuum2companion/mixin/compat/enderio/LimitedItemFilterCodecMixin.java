package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.enderio;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Codec;
import dev.ftb.mods.ftbcontinuum2companion.compat.enderio.OversizedStackCodec;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.enderio.enderio.content.filters.item.limited.LimitedItemFilter", remap = false)
public class LimitedItemFilterCodecMixin {
    @ModifyExpressionValue(
            method = "lambda$static$0",
            at =
                    @At(
                            value = "FIELD",
                            target =
                                    "Lnet/minecraft/world/item/ItemStack;OPTIONAL_CODEC:Lcom/mojang/serialization/Codec;"))
    private static Codec<ItemStack> continuum2$keepLimitsAboveStackSize(Codec<ItemStack> original) {
        return OversizedStackCodec.wrap(original);
    }
}
