package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.ae2;

import java.util.List;

import appeng.core.definitions.AEBlocks;
import appeng.worldgen.meteorite.MeteoritePlacer;

import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MeteoritePlacer.class, remap = false)
public abstract class MeteoritePlacerBudsMixin {
    @Inject(method = "getQuartzBudList", at = @At("HEAD"), cancellable = true)
    private void continuum2$certusBlocksOnly(CallbackInfoReturnable<List<BlockState>> cir) {
        cir.setReturnValue(List.of(AEBlocks.QUARTZ_BLOCK.block().defaultBlockState()));
    }
}
