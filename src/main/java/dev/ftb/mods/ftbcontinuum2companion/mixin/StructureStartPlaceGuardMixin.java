package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.WorldgenRescue;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(StructureStart.class)
public abstract class StructureStartPlaceGuardMixin {
    @WrapMethod(method = "placeInChunk")
    private void continuum2$identifyFailingStructure(
            WorldGenLevel level,
            StructureManager structureManager,
            ChunkGenerator generator,
            RandomSource random,
            BoundingBox box,
            ChunkPos chunkPos,
            Operation<Void> original) {
        try {
            original.call(level, structureManager, generator, random, box, chunkPos);
        } catch (Throwable t) {
            StructureStart self = (StructureStart) (Object) this;
            WorldgenRescue.LOGGER.error(
                    "Structure {} threw while placing into chunk {} (box {}); rethrowing unchanged, this line only records which structure was responsible",
                    self.getStructure(),
                    chunkPos,
                    box,
                    t);
            throw t;
        }
    }
}
