package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRoadStubs;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import mcjty.lostcities.worldgen.street.PlannedRoadType;
import mcjty.lostcities.worldgen.street.PlannedStreetInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BuildingInfo.class, remap = false)
public abstract class BuildingInfoRoadStubMixin {
    @ModifyReturnValue(method = "getEffectivePlannedRoadType", at = @At("RETURN"))
    private static PlannedRoadType continuum2$dropRoadStubs(
            PlannedRoadType type,
            @Local(argsOnly = true) ChunkCoord coord,
            @Local(argsOnly = true) IDimensionInfo dim,
            @Local(argsOnly = true) LostCityProfile profile,
            @Local(argsOnly = true) PlannedStreetInfo info) {
        return LostCityRoadStubs.resolve(type, coord, dim, profile, info);
    }
}
