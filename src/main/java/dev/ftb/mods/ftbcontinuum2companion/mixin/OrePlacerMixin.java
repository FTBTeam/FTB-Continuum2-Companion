package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.WorldgenRescue;

import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "com.gregtechceu.gtceu.api.data.worldgen.ores.OrePlacer", remap = false)
public abstract class OrePlacerMixin {
    @WrapMethod(method = "placeOres")
    private void continuum2$tolerateUnavailableIndicatorChunks(WorldGenLevel level, ChunkGenerator generator, ChunkAccess chunk, Operation<Void> original) {
        try {
            original.call(level, generator, chunk);
        } catch (IllegalStateException e) {
            if (!CompanionConfig.tolerateGtceuIndicatorErrors()
                || e.getMessage() == null || !e.getMessage().contains("Requested chunk unavailable")) {
                throw e;
            }
            WorldgenRescue.logOreIndicatorSkip(chunk.getPos(), e.getMessage());
        }
    }
}
