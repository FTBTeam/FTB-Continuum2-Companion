package dev.ftb.mods.ftbcontinuum2companion.mixin;

import dev.ftb.mods.ftbcontinuum2companion.drone.machine.MachineLeases;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.level.chunk.LevelChunk$BoundTickingBlockEntity")
public abstract class BlockEntityTickSkipMixin<T extends BlockEntity> {
    @Shadow
    @Final
    private T blockEntity;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void continuum2$skipSabotagedTick(CallbackInfo ci) {
        if (MachineLeases.skipTick(blockEntity)) {
            ci.cancel();
        }
    }
}
