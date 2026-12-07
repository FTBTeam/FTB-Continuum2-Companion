package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.immersiveengineering;

import blusunrize.immersiveengineering.api.multiblocks.MultiblockHandler;
import blusunrize.immersiveengineering.api.multiblocks.TemplateMultiblock;
import dev.ftb.mods.ftbcontinuum2companion.compat.ImmersiveMultiblockGate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TemplateMultiblock.class, remap = false)
public abstract class TemplateMultiblockGateMixin {
    @Inject(method = "form", at = @At("HEAD"), cancellable = true, require = 1)
    private void continuum2$refuseDisabled(
            Level level, BlockPos pos, Rotation rotation, Mirror mirror, Direction facing, CallbackInfo ci) {
        if (ImmersiveMultiblockGate.refuse((MultiblockHandler.IMultiblock) (Object) this)) {
            ci.cancel();
        }
    }
}
