package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.hephaestus;

import com.titammods.block.BasinBlockEntity;
import com.titammods.setup.ModRecipes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.titammods.block.BasinBlockEntity$4", remap = false)
public class CastingBasinInsertMixin {
    @Shadow
    @Final
    BasinBlockEntity this$0;

    @Inject(method = "insertItem", at = @At("HEAD"), cancellable = true)
    private void continuum2$insertCast(
            int slot, ItemStack stack, boolean simulate, CallbackInfoReturnable<ItemStack> cir) {
        BasinBlockEntity basin = this$0;
        if (stack.isEmpty()
                || basin.renderTimer > 0
                || !basin.tank.isEmpty()
                || !basin.inventory.getStackInSlot(BasinBlockEntity.OUTPUT).isEmpty()
                || !basin.inventory.getStackInSlot(BasinBlockEntity.CAST).isEmpty()
                || !continuum2$isCast(basin.getLevel(), stack)) {
            return;
        }
        if (!simulate) {
            basin.inventory.setStackInSlot(BasinBlockEntity.CAST, stack.copyWithCount(1));
        }
        cir.setReturnValue(stack.copyWithCount(stack.getCount() - 1));
    }

    @Inject(method = "isItemValid", at = @At("HEAD"), cancellable = true)
    private void continuum2$validCast(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (continuum2$isCast(this$0.getLevel(), stack)) {
            cir.setReturnValue(true);
        }
    }

    @Unique
    private static boolean continuum2$isCast(Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return false;
        }
        return level.getRecipeManager().getAllRecipesFor(ModRecipes.CASTING_BASIN_TYPE.get()).stream()
                .anyMatch(holder -> holder.value().matchesCast(stack));
    }
}
