package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "mcjty.lostcities.worldgen.ChunkFixer", remap = false)
public abstract class ChunkFixerMixin {
    @WrapMethod(method = "createVineStrip")
    private static void continuum2$skipVinesIntoLitChunk(
            LevelAccessor world,
            RandomSource random,
            int bottom,
            BlockState state,
            BlockPos pos,
            Operation<Void> original) {
        if (continuum2$isLit(world, pos)) {
            return;
        }
        original.call(world, random, bottom, state, pos);
    }

    @WrapMethod(method = "removeUnsupportedVines")
    private static void continuum2$skipVineRemovalInLitChunk(
            LevelAccessor world,
            Block block,
            int x1,
            int z1,
            int x2,
            int z2,
            int yMin,
            int yMax,
            Operation<Void> original) {
        if (continuum2$isLit(world, new BlockPos(x1, yMin, z1))
                || continuum2$isLit(world, new BlockPos(x2, yMin, z2))) {
            return;
        }
        original.call(world, block, x1, z1, x2, z2, yMin, yMax);
    }

    @WrapMethod(method = "removeUnsupportedVinesInColumn")
    private static void continuum2$skipColumnVineRemovalInLitChunk(
            LevelAccessor world, int x, int z, Operation<Void> original) {
        if (continuum2$isLit(world, new BlockPos(x, world.getMinBuildHeight(), z))) {
            return;
        }
        original.call(world, x, z);
    }

    @Unique
    private static boolean continuum2$isLit(LevelAccessor world, BlockPos pos) {
        return CompanionConfig.preventLostCitiesLitChunkWrites()
                && world.getChunk(pos).getPersistedStatus().isOrAfter(ChunkStatus.INITIALIZE_LIGHT);
    }
}
