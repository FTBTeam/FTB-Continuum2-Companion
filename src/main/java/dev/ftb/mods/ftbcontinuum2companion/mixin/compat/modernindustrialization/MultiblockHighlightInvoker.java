package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.client.machines.multiblocks.MultiblockHighlight;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = MultiblockHighlight.class, remap = false)
public interface MultiblockHighlightInvoker {
    @Invoker("end")
    static void continuum2$end(RenderLevelStageEvent event) {
        throw new AssertionError();
    }
}
