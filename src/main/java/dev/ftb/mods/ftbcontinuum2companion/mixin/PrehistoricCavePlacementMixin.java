package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.mojang.datafixers.util.Either;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.CaveTerrainFit;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.Optional;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(JigsawStructure.class)
public abstract class PrehistoricCavePlacementMixin {
    @Shadow
    @Final
    private Holder<StructureTemplatePool> startPool;

    @Inject(method = "findGenerationPoint", at = @At("RETURN"), cancellable = true)
    private void continuum2$checkCaveTerrain(
            Structure.GenerationContext context, CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
        if (!startPool
                        .unwrapKey()
                        .map(key -> key.location().equals(ResourceLocation.parse("ftb:prehistory/cave/enterance")))
                        .orElse(false)
                || cir.getReturnValue().isEmpty()) {
            return;
        }

        Structure.GenerationStub stub = cir.getReturnValue().orElseThrow();
        StructurePiecesBuilder builder = stub.getPiecesBuilder();
        Long2IntOpenHashMap heights = new Long2IntOpenHashMap();
        IntBinaryOperator surface = (x, z) -> heights.computeIfAbsent(
                ChunkPos.asLong(x, z),
                key -> context.chunkGenerator()
                        .getFirstOccupiedHeight(
                                x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState()));

        for (StructurePiece piece : builder.build().pieces()) {
            BoundingBox box = piece.getBoundingBox();
            boolean entrance = piece instanceof PoolElementStructurePiece poolPiece
                    && (Object) poolPiece.getElement() instanceof SinglePoolElementAccessor single
                    && single.continuum2$template()
                            .left()
                            .map(id -> id.getNamespace().equals("ftb")
                                    && id.getPath().startsWith("prehistory/cave/entrance/"))
                            .orElse(false);
            // The entrance is intentionally open above ground. Its base still needs support.
            // The 48-block shaft is NOT a surface piece for this check, even though it is
            // exempt from encapsulation to keep terrain from sealing the entrance connection.
            int requiredY = entrance ? box.minY() : box.maxY();
            if (!CaveTerrainFit.fits(box.minX(), box.minZ(), box.maxX(), box.maxZ(), requiredY, surface)) {
                cir.setReturnValue(Optional.empty());
                return;
            }
        }
        // Reuse the validated assembly. Running the deferred generator a second time consumes
        // more random values and can produce a different layout from the one checked above.
        cir.setReturnValue(Optional.of(new Structure.GenerationStub(stub.position(), Either.right(builder))));
    }
}
