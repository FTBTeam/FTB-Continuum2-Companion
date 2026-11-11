package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.iris;

import dev.ftb.mods.ftbcontinuum2companion.client.ShaderBlockAliases;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.irisshaders.iris.shaderpack.materialmap.BlockMaterialMapping", remap = false)
public abstract class BlockMaterialMappingMixin {
    @Inject(method = "createBlockStateIdMap", at = @At("RETURN"), remap = false)
    private static void continuum2$aliasBlocks(CallbackInfoReturnable<Object2IntMap<BlockState>> cir) {
        ShaderBlockAliases.apply(cir.getReturnValue());
    }
}
