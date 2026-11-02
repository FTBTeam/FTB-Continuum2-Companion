package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "mcjty.lostcities.worldgen.LostCityTerrainFeature", remap = false)
public abstract class LostCityTerrainFluidMixin {
    // moveDown skips fluids while finding solid ground, but must still clear them
    // above the replacement surface. Otherwise river water stays suspended in air.
    @Redirect(
            method = "moveDown",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lmcjty/lostcities/worldgen/LostCityTerrainFeature;isEmpty(Lnet/minecraft/world/level/block/state/BlockState;)Z"),
            require = 1)
    private boolean continuum2$trackFluidsForClearing(BlockState state) {
        return state.isAir();
    }

    // A waterlogged surface can also enter the six-block terrain buffer. Do not
    // carry its fluid into a new height when the ground is lowered or raised.
    @ModifyExpressionValue(
            method = {"moveDown", "moveUp"},
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lmcjty/lostcities/worldgen/ChunkDriver;getBlock(III)Lnet/minecraft/world/level/block/state/BlockState;"),
            require = 2)
    private BlockState continuum2$dryRelocatedSurface(BlockState state) {
        return state.hasProperty(BlockStateProperties.WATERLOGGED)
                ? state.setValue(BlockStateProperties.WATERLOGGED, false)
                : state;
    }
}
