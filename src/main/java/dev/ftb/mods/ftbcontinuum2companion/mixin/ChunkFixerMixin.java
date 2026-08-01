package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "mcjty.lostcities.worldgen.ChunkFixer", remap = false)
public abstract class ChunkFixerMixin {
    @WrapMethod(method = "createVineStrip", remap = false)
    private static void continuum2$skipVinesIntoLitChunk(LevelAccessor world, int bottom, BlockState state, BlockPos pos, BlockPos vineHolderPos, Operation<Void> original) {
        if (dev.ftb.mods.ftbcontinuum2companion.CompanionConfig.preventLostCitiesLitChunkWrites()
            && world.getChunk(pos).getPersistedStatus().isOrAfter(ChunkStatus.INITIALIZE_LIGHT)) {
            return;
        }
        original.call(world, bottom, state, pos, vineHolderPos);
    }
}
