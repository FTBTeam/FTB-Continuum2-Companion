package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityTunnels;
import mcjty.lostcities.worldgen.LostCityTerrainFeature;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import mcjty.lostcities.worldgen.lost.Transform;
import mcjty.lostcities.worldgen.lost.cityassets.IBuildingPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = LostCityTerrainFeature.class, remap = false)
public abstract class LostCityStreetRampMixin {
    @WrapWithCondition(
            method = "generateStreet",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lmcjty/lostcities/worldgen/LostCityTerrainFeature;generatePart(Lmcjty/lostcities/worldgen/lost/BuildingInfo;Lmcjty/lostcities/worldgen/lost/cityassets/IBuildingPart;Lmcjty/lostcities/worldgen/lost/Transform;IIILmcjty/lostcities/worldgen/LostCityTerrainFeature$HardAirSetting;)I"))
    private boolean continuum2$noFountainOverRamps(
            LostCityTerrainFeature feature,
            BuildingInfo info,
            IBuildingPart part,
            Transform transform,
            int ox,
            int oy,
            int oz,
            LostCityTerrainFeature.HardAirSetting air) {
        return !LostCityTunnels.isRamp(info.getRailInfo().getType());
    }
}
