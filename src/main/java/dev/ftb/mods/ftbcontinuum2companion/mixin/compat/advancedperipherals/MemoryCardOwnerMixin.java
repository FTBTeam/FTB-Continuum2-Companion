package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.advancedperipherals;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.srendi.advancedperipherals.common.blocks.blockentities.InventoryManagerEntity;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = InventoryManagerEntity.class, remap = false)
public abstract class MemoryCardOwnerMixin {
    @WrapOperation(
            method = "setItem",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/item/ItemStack;remove(Ljava/util/function/Supplier;)Ljava/lang/Object;"))
    @SuppressWarnings({"rawtypes", "unchecked"})
    private Object continuum2$keepMemoryCardOwner(ItemStack stack, Supplier component, Operation<Object> original) {
        if (!CompanionConfig.keepMemoryCardOwner()) {
            return original.call(stack, component);
        }
        return stack.get(component);
    }
}
