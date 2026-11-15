package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.excessiveutilities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.aaronhowser.mods.excessive_utilities.block.DrumBlock", remap = false)
public class DrumFullBucketMixin {
    @Inject(method = "useItemOn", at = @At("RETURN"), cancellable = true)
    private void continuum2$keepFluidContainers(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit,
            CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (cir.getReturnValue() == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                && stack.getCapability(Capabilities.FluidHandler.ITEM) != null) {
            cir.setReturnValue(ItemInteractionResult.CONSUME);
        }
    }
}
