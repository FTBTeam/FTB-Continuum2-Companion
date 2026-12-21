package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nuclearcraft;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// ModernFix dynamic_resources answers an unregistered side_config/<block> model with null, not the missing model
@Pseudo
@Mixin(targets = "igentuman.nc.client.model.SideConfigFaces", remap = false)
public abstract class SideConfigNullModelMixin {
    @Inject(
            method =
                    "findFace(Lnet/minecraft/client/resources/model/BakedModel;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;",
            at = @At("HEAD"),
            cancellable = true)
    private static void continuum2$skipNullModel(
            BakedModel model, BlockState state, Direction side, CallbackInfoReturnable<TextureAtlasSprite> cir) {
        if (model == null) {
            cir.setReturnValue(null);
        }
    }
}
