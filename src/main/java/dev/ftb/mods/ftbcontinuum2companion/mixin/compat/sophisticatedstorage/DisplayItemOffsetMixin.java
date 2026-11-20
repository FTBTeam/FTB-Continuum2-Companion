package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.sophisticatedstorage;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedstorage.client.render.DisplayItemRenderer", remap = false)
public abstract class DisplayItemOffsetMixin {
    @Unique
    private static final RandomSource CONTINUUM2$RANDOM = RandomSource.create(42L);

    @ModifyExpressionValue(
            method = "calculateOffsetFromModelOrShape",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/BakedModel;isCustomRenderer()Z"),
            require = 0)
    private static boolean continuum2$useShapeWithoutQuads(
            boolean customRenderer, @Local(argsOnly = true) BakedModel model) {
        return customRenderer || continuum2$hasNoQuads(model);
    }

    @Unique
    private static boolean continuum2$hasNoQuads(BakedModel model) {
        if (!model.getQuads(null, null, CONTINUUM2$RANDOM, ModelData.EMPTY, null)
                .isEmpty()) {
            return false;
        }
        for (Direction direction : Direction.values()) {
            if (!model.getQuads(null, direction, CONTINUUM2$RANDOM, ModelData.EMPTY, null)
                    .isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
