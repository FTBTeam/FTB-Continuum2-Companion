package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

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

    @WrapOperation(
            method = "updateAdjacent",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/block/state/BlockState;updateShape(Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState continuum2$keepAttachedBlocks(
            BlockState neighbor,
            Direction direction,
            BlockState placed,
            LevelAccessor level,
            BlockPos pos,
            BlockPos placedPos,
            Operation<BlockState> original) {
        BlockState updated = original.call(neighbor, direction, placed, level, pos, placedPos);
        if (CompanionConfig.keepLostCitiesAttachedBlocks() && updated.isAir() && !neighbor.isAir() && !placed.isAir()) {
            return neighbor;
        }
        return updated;
    }

    @Inject(method = "canAttach", at = @At("HEAD"), cancellable = true)
    private static void continuum2$vanillaAttach(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (!CompanionConfig.vanillaLostCitiesConnections()) {
            return;
        }
        if (state.isAir() || Block.isExceptionForConnection(state)) {
            cir.setReturnValue(false);
            return;
        }
        Block block = state.getBlock();
        cir.setReturnValue(block instanceof CrossCollisionBlock
                || block instanceof WallBlock
                || block instanceof FenceGateBlock
                || state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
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
