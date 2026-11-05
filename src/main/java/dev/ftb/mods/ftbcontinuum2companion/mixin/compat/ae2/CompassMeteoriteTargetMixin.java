package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.ae2;

import appeng.core.definitions.AEBlocks;
import appeng.server.services.compass.ServerCompassService;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ftb.mods.ftbcontinuum2companion.compat.ae2.MeteoriteCompass;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// spawnPressesInMeteorites = false also removes the Mysterious Cube, the only block the compass indexes
@Mixin(value = ServerCompassService.class, remap = false)
public abstract class CompassMeteoriteTargetMixin {
    @WrapOperation(
            method =
                    "updateArea(Lappeng/server/services/compass/CompassRegion;Lnet/minecraft/world/level/chunk/ChunkAccess;I)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/chunk/PalettedContainer;count(Lnet/minecraft/world/level/chunk/PalettedContainer$CountConsumer;)V"))
    private static void continuum2$meteoriteChunksOnly(
            PalettedContainer<BlockState> states,
            PalettedContainer.CountConsumer<BlockState> counter,
            Operation<Void> original,
            @Local(argsOnly = true) ChunkAccess chunk) {
        if (MeteoriteCompass.isInMeteorite(chunk)) {
            original.call(states, counter);
        }
    }

    @ModifyExpressionValue(
            method =
                    "updateArea(Lappeng/server/services/compass/CompassRegion;Lnet/minecraft/world/level/chunk/ChunkAccess;I)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lappeng/block/misc/MysteriousCubeBlock;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState continuum2$certusTarget(BlockState cube) {
        return AEBlocks.QUARTZ_BLOCK.block().defaultBlockState();
    }
}
