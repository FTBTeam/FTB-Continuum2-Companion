package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.fossilslegacy;

import mezz.jei.api.ingredients.subtypes.UidContext;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "willatendo.fossilslegacy.server.jei.interpreter.ArticulatedFossilSubtypeInterpreter", remap = false)
public class ArticulatedFossilSubtypeInterpreterMixin {
    @Unique
    private static final ResourceLocation continuum2$FOSSIL_VARIANT =
            ResourceLocation.fromNamespaceAndPath("fossilslegacy", "fossil_variant");

    @Unique
    private static boolean continuum2$hasVariant(ItemStack stack) {
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(continuum2$FOSSIL_VARIANT);
        return type != null && stack.get(type) != null;
    }

    @Inject(
            method =
                    "getSubtypeData(Lnet/minecraft/world/item/ItemStack;Lmezz/jei/api/ingredients/subtypes/UidContext;)Ljava/lang/Object;",
            at = @At("HEAD"),
            cancellable = true)
    private void continuum2$subtypeDataWithoutVariant(
            ItemStack stack, UidContext context, CallbackInfoReturnable<Object> cir) {
        if (!continuum2$hasVariant(stack)) {
            cir.setReturnValue(null);
        }
    }

    @Inject(
            method = "getStringName(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/String;",
            at = @At("HEAD"),
            cancellable = true)
    private void continuum2$stringNameWithoutVariant(ItemStack stack, CallbackInfoReturnable<String> cir) {
        if (!continuum2$hasVariant(stack)) {
            cir.setReturnValue("");
        }
    }
}
