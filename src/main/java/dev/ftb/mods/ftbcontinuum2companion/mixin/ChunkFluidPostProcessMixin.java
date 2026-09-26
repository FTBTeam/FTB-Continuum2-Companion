package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.FluidSettleQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelChunk.class)
public abstract class ChunkFluidPostProcessMixin {
    @Unique
    private static final ThreadLocal<long[]> continuum2$deadline = ThreadLocal.withInitial(() -> new long[1]);

    @Inject(method = "postProcessGeneration()V", at = @At("HEAD"))
    private void continuum2$startFluidBudget(CallbackInfo ci) {
        continuum2$deadline.get()[0] = System.nanoTime() + CompanionConfig.chunkFluidBudgetMillis() * 1_000_000L;
    }

    @WrapOperation(
            method = "postProcessGeneration()V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/material/FluidState;tick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private void continuum2$budgetFluidTick(FluidState state, Level level, BlockPos pos, Operation<Void> original) {
        if (!CompanionConfig.budgetChunkFluidSettling() || !(level instanceof ServerLevel serverLevel)) {
            original.call(state, level, pos);
            return;
        }
        if (System.nanoTime() < continuum2$deadline.get()[0]) {
            original.call(state, level, pos);
            return;
        }
        if (!FluidSettleQueue.defer(serverLevel, pos)) {
            original.call(state, level, pos);
        }
    }
}
