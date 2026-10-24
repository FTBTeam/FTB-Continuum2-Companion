package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.TerrainExemptions;
import it.unimi.dsi.fastutil.objects.ObjectList;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Beardifier.class)
public abstract class BeardifierTerrainExemptMixin {
    @WrapOperation(
            method = "lambda$forStructuresInChunk$2",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lit/unimi/dsi/fastutil/objects/ObjectList;add(Ljava/lang/Object;)Z",
                            ordinal = 1))
    private static boolean continuum2$skipExemptPiece(
            ObjectList<Object> list,
            Object rigid,
            Operation<Boolean> original,
            @Local PoolElementStructurePiece piece) {
        return !TerrainExemptions.exempt(piece) && original.call(list, rigid);
    }

    @WrapOperation(
            method = "lambda$forStructuresInChunk$2",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lit/unimi/dsi/fastutil/objects/ObjectList;add(Ljava/lang/Object;)Z",
                            ordinal = 2))
    private static boolean continuum2$skipExemptJunction(
            ObjectList<Object> list,
            Object junction,
            Operation<Boolean> original,
            @Local PoolElementStructurePiece piece) {
        return !TerrainExemptions.exempt(piece) && original.call(list, junction);
    }
}
