package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.createtiers;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.createtiers.client.TieredKineticBlockEntityRenderer", remap = false)
public abstract class TieredKineticRendererAxisMixin {
    @Redirect(
            method = {"renderShaft", "renderPoweredShaft", "renderCogwheel", "renderEncasedShaft"},
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/createmod/catnip/render/CachedBuffers;partial(Ldev/engine_room/flywheel/lib/model/baked/PartialModel;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/createmod/catnip/render/SuperByteBuffer;"))
    private SuperByteBuffer continuum2$faceRotationAxis(PartialModel model, BlockState state) {
        if (!state.hasProperty(BlockStateProperties.AXIS)) {
            return CachedBuffers.partial(model, state);
        }
        Direction facing = Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(BlockStateProperties.AXIS));
        return CachedBuffers.partialFacingVertical(model, state, facing);
    }
}
