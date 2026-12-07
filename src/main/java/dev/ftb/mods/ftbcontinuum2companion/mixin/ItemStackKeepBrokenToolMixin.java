package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.compat.hephaestustools.HephaestusBrokenTools;
import dev.ftb.mods.ftbcontinuum2companion.compat.pickletweaks.PickleTweaksBrokenTools;
import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
public abstract class ItemStackKeepBrokenToolMixin {
    @WrapOperation(
            method =
                    "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"),
            require = 1)
    private void continuum2$keepBrokenTool(ItemStack stack, int amount, Operation<Void> original) {
        if (!continuum2$keepsBrokenTool(stack)) {
            original.call(stack, amount);
        }
    }

    @WrapOperation(
            method =
                    "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"),
            require = 1)
    private void continuum2$skipBreakCallback(Consumer<Object> onBreak, Object item, Operation<Void> original) {
        if (!continuum2$keepsBrokenTool((ItemStack) (Object) this)) {
            original.call(onBreak, item);
        }
    }

    @Unique
    private static boolean continuum2$keepsBrokenTool(ItemStack stack) {
        return HephaestusBrokenTools.isTool(stack) || PickleTweaksBrokenTools.isProtectedTool(stack);
    }
}
