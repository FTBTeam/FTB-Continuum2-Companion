package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.client.machines.multiblocks.MultiblockHighlight;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.MultiblockHighlightShaders;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = MultiblockHighlight.class, remap = false)
public class MultiblockHighlightMixin {
    @WrapMethod(method = "end")
    private static void continuum2$deferUnderShaders(RenderLevelStageEvent event, Operation<Void> original) {
        if (MultiblockHighlightShaders.shouldDefer(event)) {
            return;
        }
        original.call(event);
    }
}
