package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.guideme;

import guideme.document.LytRect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "guideme.document.interaction.ContentTooltip$1", remap = false)
public class ContentTooltipViewportMixin {
    @Unique
    private static final int continuum2$EXTENT = 1_000_000;

    @ModifyArg(
            method = {"renderText", "renderImage"},
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lguideme/render/SimpleRenderContext;<init>(Lguideme/document/LytRect;Lnet/minecraft/client/gui/GuiGraphics;)V"),
            index = 0)
    private LytRect continuum2$unboundedTooltipViewport(LytRect viewport) {
        return new LytRect(-continuum2$EXTENT, -continuum2$EXTENT, 2 * continuum2$EXTENT, 2 * continuum2$EXTENT);
    }
}
