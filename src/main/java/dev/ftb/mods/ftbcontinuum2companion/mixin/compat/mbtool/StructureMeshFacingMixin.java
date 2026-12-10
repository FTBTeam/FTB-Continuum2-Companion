package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.mbtool;

import dev.ftb.mods.ftbcontinuum2companion.compat.mbtool.MbtoolPreviewFacing;
import igentuman.mbtool.client.render.StructureMesh;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = StructureMesh.class, remap = false)
public abstract class StructureMeshFacingMixin {
    @Redirect(
            method = "rebuild",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/resources/model/BakedModel;getModelData(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/neoforged/neoforge/client/model/data/ModelData;)Lnet/neoforged/neoforge/client/model/data/ModelData;",
                            remap = false),
            require = 0)
    private ModelData continuum2$controllerFront(
            BakedModel model, BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData original) {
        return MbtoolPreviewFacing.modelData(model, level, pos, state, original);
    }
}
