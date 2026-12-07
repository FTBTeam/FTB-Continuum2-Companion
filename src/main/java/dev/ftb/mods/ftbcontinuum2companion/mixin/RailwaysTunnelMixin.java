package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailEnds;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityTunnels;
import java.util.List;
import java.util.Set;
import mcjty.lostcities.worldgen.gen.Railways;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import mcjty.lostcities.worldgen.lost.Railway;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Railways.class, remap = false)
public abstract class RailwaysTunnelMixin {
    @ModifyExpressionValue(
            method = "generateRailways",
            at = @At(value = "INVOKE", target = "Lmcjty/lostcities/worldgen/lost/Railway$RailChunkInfo;getRails()I"))
    private static int continuum2$twoTrackLines(int rails) {
        return LostCityTunnels.trackCount(rails);
    }

    @ModifyExpressionValue(
            method = "generateRailways",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lmcjty/lostcities/worldgen/lost/regassets/data/RailwayParts;railsDown2()Ljava/util/List;"))
    private static List<String> continuum2$rampByDepth(
            List<String> parts,
            @Local(argsOnly = true) BuildingInfo info,
            @Local(argsOnly = true) Railway.RailChunkInfo railInfo) {
        return LostCityTunnels.rampParts(parts, info.cityLevel, railInfo.getLevel());
    }

    @ModifyExpressionValue(
            method = "generateRailways",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lmcjty/lostcities/worldgen/lost/regassets/data/RailwayParts;rails3Split()Ljava/util/List;"))
    private static List<String> continuum2$closedSplit(
            List<String> parts,
            @Local(argsOnly = true) BuildingInfo info,
            @Local(argsOnly = true) Railway.RailChunkInfo railInfo) {
        return LostCityRailEnds.hallParts(parts, LostCityRailEnds.SPLIT, info, railInfo);
    }

    @ModifyExpressionValue(
            method = "generateRailways",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lmcjty/lostcities/worldgen/lost/regassets/data/RailwayParts;railsBend()Ljava/util/List;"))
    private static List<String> continuum2$closedBend(
            List<String> parts,
            @Local(argsOnly = true) BuildingInfo info,
            @Local(argsOnly = true) Railway.RailChunkInfo railInfo) {
        return LostCityRailEnds.hallParts(parts, LostCityRailEnds.BEND, info, railInfo);
    }

    @WrapOperation(
            method = "generateRailways",
            at = @At(value = "INVOKE", target = "Ljava/util/Set;contains(Ljava/lang/Object;)Z"))
    private static boolean continuum2$coverCreateTrack(Set<?> rails, Object state, Operation<Boolean> original) {
        return original.call(rails, state) || LostCityTunnels.isTrack(state);
    }
}
