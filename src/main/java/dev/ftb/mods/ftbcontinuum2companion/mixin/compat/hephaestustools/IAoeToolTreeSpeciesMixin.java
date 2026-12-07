package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.hephaestustools;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.titammods.hephaestus_tools.tools.aoe.IAoeTool;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = IAoeTool.class, remap = false)
public interface IAoeToolTreeSpeciesMixin {
    @WrapOperation(
            method = "treeExtraBlocks",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean continuum2$sameSpecies(BlockState candidate, Block origin, Operation<Boolean> original) {
        if (original.call(candidate, origin)) {
            return true;
        }
        if (!candidate.is(BlockTags.LOGS)) {
            return false;
        }
        Set<TagKey<Block>> originSpecies = origin.defaultBlockState()
                .getTags()
                .filter(tag -> {
                    String path = tag.location().getPath();
                    return path.endsWith("_logs") && !path.contains("/") && !path.contains("stripped");
                })
                .collect(Collectors.toSet());
        return candidate.getTags().anyMatch(originSpecies::contains);
    }
}
