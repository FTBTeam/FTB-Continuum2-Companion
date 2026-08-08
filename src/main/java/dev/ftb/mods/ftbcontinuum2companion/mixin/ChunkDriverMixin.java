package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "mcjty.lostcities.worldgen.ChunkDriver", remap = false)
public abstract class ChunkDriverMixin {
    @Shadow
    private ChunkAccess primer;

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

    @Inject(method = "actuallyGenerate", at = @At("TAIL"), remap = false)
    private void continuum2$recalcSectionCounts(ChunkAccess chunk, CallbackInfo ci) {
        if (!dev.ftb.mods.ftbcontinuum2companion.CompanionConfig.recalcLostCitiesSectionCounts()) {
            return;
        }
        recalc(this.primer);
        if (chunk != this.primer) {
            recalc(chunk);
        }
    }

    private static void recalc(ChunkAccess target) {
        if (target == null) {
            return;
        }
        for (LevelChunkSection section : target.getSections()) {
            if (section != null) {
                section.recalcBlockCounts();
            }
        }
    }
}
