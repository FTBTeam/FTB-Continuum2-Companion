package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.xycraft;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "tv.soaryn.xycraft.machines.compat.viewers.ExtractorViewerCommon", remap = false)
public abstract class ExtractorViewerFireMixin {
    @ModifyReturnValue(method = "lambda$handleIntegration$3", at = @At("RETURN"), require = 1)
    private static ItemStack continuum2$showFire(ItemStack stack, @Local(argsOnly = true) BlockState state) {
        if (!stack.isEmpty() || !(state.getBlock() instanceof BaseFireBlock)) {
            return stack;
        }
        ItemStack standIn = new ItemStack(Items.FLINT_AND_STEEL);
        standIn.set(DataComponents.ITEM_NAME, state.getBlock().getName());
        return standIn;
    }
}
