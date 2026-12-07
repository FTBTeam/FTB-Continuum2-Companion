package dev.ftb.mods.ftbcontinuum2companion.mixin;

import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityOilReservoirs;
import java.util.Random;
import mcjty.lostcities.worldgen.LostCityTerrainFeature;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import mcjty.lostcities.worldgen.lost.Transform;
import mcjty.lostcities.worldgen.lost.cityassets.Building;
import mcjty.lostcities.worldgen.lost.cityassets.ScatteredBuilding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "mcjty.lostcities.worldgen.gen.Scattered", remap = false)
public abstract class LostCityScatteredOilMixin {
    @Inject(method = "generateScatteredBuilding", at = @At("TAIL"), require = 1)
    private static void continuum2$placeOilReservoir(
            LostCityTerrainFeature feature,
            BuildingInfo info,
            Building building,
            Random rand,
            int lowestLevel,
            ScatteredBuilding.TerrainFix terrainFix,
            String supportPartName,
            Transform transform,
            CallbackInfo ci) {
        LostCityOilReservoirs.place(feature, info, building, lowestLevel, transform);
    }
}
