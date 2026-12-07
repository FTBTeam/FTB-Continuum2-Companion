package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.cookingforblockheads;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.blay09.mods.balm.neoforge.NeoForgeBalm$2", remap = false)
public abstract class SinkFluidCapabilityMixin {
    private static final String SINK = "net.blay09.mods.cookingforblockheads.block.entity.SinkBlockEntity";

    @Inject(
            method =
                    "apply(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/core/Direction;)Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;",
            at = @At("HEAD"),
            cancellable = true,
            require = 1)
    private void continuum2$hideSinkTank(
            BlockEntity blockEntity, Direction side, CallbackInfoReturnable<IFluidHandler> cir) {
        if (blockEntity != null && SINK.equals(blockEntity.getClass().getName())) {
            cir.setReturnValue(null);
        }
    }
}
