package dev.ftb.mods.ftbcontinuum2companion.mixin;

import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityTerrainCaps;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BuildingInfo.class, remap = false)
public abstract class BuildingInfoTerrainCapMixin {
    @Shadow
    @Final
    public ChunkCoord coord;

    @Inject(method = "getDesiredMaxHeightL2", at = @At("RETURN"), cancellable = true)
    private void continuum2$settleTerrainCap(CallbackInfoReturnable<BuildingInfo.MinMax> cir) {
        BuildingInfo.MinMax computed = cir.getReturnValue();
        if (computed != null) {
            cir.setReturnValue(LostCityTerrainCaps.settle(coord, computed));
        }
    }
}
