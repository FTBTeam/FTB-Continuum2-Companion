package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityTunnels;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import mcjty.lostcities.worldgen.lost.Railway;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BuildingInfo.class, remap = false)
public abstract class BuildingInfoRampMixin {
    @ModifyExpressionValue(
            method = "checkBuildingPossibility",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lmcjty/lostcities/worldgen/lost/regassets/data/WorldSettings;railPartHeight6()I"))
    private static int continuum2$noBuildingOverRamps(int partLevel, @Local Railway.RailChunkInfo info) {
        return LostCityTunnels.buildingClearance(partLevel, info.getType());
    }
}
