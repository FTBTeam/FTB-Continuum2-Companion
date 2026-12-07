package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.farmersdelight;

import dev.ftb.mods.ftbcontinuum2companion.compat.hephaestustools.HephaestusBrokenTools;
import dev.ftb.mods.ftbcontinuum2companion.compat.pickletweaks.PickleTweaksBrokenTools;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity", remap = false)
public abstract class CuttingBoardBrokenToolMixin {
    @Inject(
            method =
                    "processStoredItemUsingTool(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 1)
    private void continuum2$refuseBrokenTool(ItemStack tool, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (HephaestusBrokenTools.isBroken(tool) || PickleTweaksBrokenTools.isBroken(tool)) {
            cir.setReturnValue(false);
        }
    }
}
