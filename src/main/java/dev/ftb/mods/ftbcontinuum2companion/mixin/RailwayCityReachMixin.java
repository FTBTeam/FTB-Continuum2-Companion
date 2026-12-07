package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailReach;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.Railway;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Railway.class, remap = false)
public abstract class RailwayCityReachMixin {
    @WrapOperation(
            method = "getRailChunkTypeInternal",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lmcjty/lostcities/worldgen/lost/BuildingInfo;isCityRaw(Lmcjty/lostcities/varia/ChunkCoord;Lmcjty/lostcities/worldgen/IDimensionInfo;Lmcjty/lostcities/config/LostCityProfile;)Z"),
            require = 1)
    private static boolean continuum2$cityWithinReach(
            ChunkCoord probe,
            IDimensionInfo dimension,
            LostCityProfile profile,
            Operation<Boolean> original,
            @Local(argsOnly = true) ChunkCoord node) {
        if (original.call(probe, dimension, profile)) {
            return true;
        }
        return !probe.equals(node) && LostCityRailReach.betweenCities(node, probe, dimension, profile);
    }
}
