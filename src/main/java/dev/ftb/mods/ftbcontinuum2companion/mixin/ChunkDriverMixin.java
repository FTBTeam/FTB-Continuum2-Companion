package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "mcjty.lostcities.worldgen.ChunkDriver", remap = false)
public abstract class ChunkDriverMixin {
    @WrapOperation(
            method = "updateAdjacent",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/LevelAccessor;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean continuum2$skipShapeUpdateIntoLitChunk(
            LevelAccessor region, BlockPos pos, BlockState state, int flags, Operation<Boolean> original) {
        if (CompanionConfig.preventLostCitiesLitChunkWrites()
                && region.getChunk(pos).getPersistedStatus().isOrAfter(ChunkStatus.INITIALIZE_LIGHT)) {
            return true;
        }
        return original.call(region, pos, state, flags);
    }

    @Inject(method = "actuallyGenerate", at = @At("TAIL"))
    private void continuum2$recalcSectionCounts(ChunkAccess chunk, CallbackInfo ci) {
        if (chunk == null) {
            return;
        }
        continuum2$dropOrphanBlockEntities(chunk);
        if (CompanionConfig.recalcLostCitiesSectionCounts()) {
            continuum2$recalc(chunk);
        }
    }

    @Unique
    private static void continuum2$dropOrphanBlockEntities(ChunkAccess chunk) {
        for (BlockPos pos : List.copyOf(chunk.getBlockEntitiesPos())) {
            if (!continuum2$storedState(chunk, pos).hasBlockEntity()) {
                chunk.removeBlockEntity(pos);
            }
        }
    }

    @Unique
    private static BlockState continuum2$storedState(ChunkAccess chunk, BlockPos pos) {
        if (chunk.isOutsideBuildHeight(pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(pos.getY()));
        return section.getStates().get(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
    }

    @Unique
    private static void continuum2$recalc(ChunkAccess target) {
        for (LevelChunkSection section : target.getSections()) {
            if (section != null) {
                section.recalcBlockCounts();
            }
        }
    }
}
