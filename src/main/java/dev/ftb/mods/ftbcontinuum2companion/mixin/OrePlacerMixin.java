package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.gregtechceu.gtceu.api.data.worldgen.ores.OrePlacer;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.WorldgenRescue;

import net.minecraft.ReportedException;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = OrePlacer.class, remap = false)
public abstract class OrePlacerMixin {
    @WrapMethod(method = "placeOres", require = 1)
    private void continuum2$tolerateUnavailableIndicatorChunks(WorldGenLevel level, ChunkGenerator generator, ChunkAccess chunk, Operation<Void> original) {
        try {
            original.call(level, generator, chunk);
        } catch (ReportedException | IllegalStateException e) {
            String reason = continuum2$unavailableChunkReason(e);
            if (reason == null || !CompanionConfig.tolerateGtceuIndicatorErrors()) {
                throw e;
            }
            WorldgenRescue.logOreIndicatorSkip(chunk.getPos(), reason);
        }
    }

    @Nullable
    private static String continuum2$unavailableChunkReason(Throwable error) {
        Throwable cursor = error;
        for (int depth = 0; cursor != null && depth < 8; depth++) {
            String message = cursor.getMessage();
            if (message != null && message.contains("Requested chunk unavailable")) {
                return message;
            }
            cursor = cursor.getCause() == cursor ? null : cursor.getCause();
        }
        return null;
    }
}
