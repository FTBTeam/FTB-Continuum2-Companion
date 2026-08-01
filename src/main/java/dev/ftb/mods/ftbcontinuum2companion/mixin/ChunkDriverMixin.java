package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "mcjty.lostcities.worldgen.ChunkDriver", remap = false)
public abstract class ChunkDriverMixin {
    @WrapOperation(
        method = "updateAdjacent",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"),
        remap = false
    )
    private boolean continuum2$skipShapeUpdateIntoLitChunk(LevelAccessor region, BlockPos pos, BlockState state, int flags, Operation<Boolean> original) {
        if (!dev.ftb.mods.ftbcontinuum2companion.CompanionConfig.preventLostCitiesLitChunkWrites()) {
            return original.call(region, pos, state, flags);
        }
        return true;
    }
}
