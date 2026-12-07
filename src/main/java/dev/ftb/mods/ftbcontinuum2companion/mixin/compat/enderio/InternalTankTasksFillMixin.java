package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.enderio;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.enderio.enderio.content.storage.fluid_tank.InternalTankTasks", remap = false)
public class InternalTankTasksFillMixin {
    @ModifyExpressionValue(
            method = "fillInternal",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/enderio/enderio/foundation/io/fluid/TankAccess;fill(Lcom/enderio/enderio/foundation/attachment/FluidTankUser;Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I",
                            ordinal = 0))
    private static int continuum2$limitToDrainable(
            int filled, @Local IFluidHandlerItem fluidHandlerItem, @Local FluidStack availableFluid) {
        if (filled <= 0) {
            return filled;
        }
        int drainable = fluidHandlerItem
                .drain(availableFluid.copyWithAmount(filled), IFluidHandler.FluidAction.SIMULATE)
                .getAmount();
        return Math.min(filled, drainable);
    }

    @WrapOperation(
            method = "fillInternal",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/neoforged/neoforge/fluids/capability/IFluidHandlerItem;getContainer()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack continuum2$drainBeforeContainer(
            IFluidHandlerItem fluidHandlerItem,
            Operation<ItemStack> original,
            @Local FluidStack availableFluid,
            @Local int filled) {
        fluidHandlerItem.drain(availableFluid.copyWithAmount(filled), IFluidHandler.FluidAction.EXECUTE);
        return original.call(fluidHandlerItem);
    }
}
