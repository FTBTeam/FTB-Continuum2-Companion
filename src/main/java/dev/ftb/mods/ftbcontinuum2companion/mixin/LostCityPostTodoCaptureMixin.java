package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityPostTodos;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "mcjty.lostcities.worldgen.LostCityTerrainFeature", remap = false)
public abstract class LostCityPostTodoCaptureMixin {
    @WrapOperation(
            method = "generate",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lmcjty/lostcities/worldgen/lost/BuildingInfo;getBuildingInfo(Lmcjty/lostcities/varia/ChunkCoord;Lmcjty/lostcities/worldgen/IDimensionInfo;)Lmcjty/lostcities/worldgen/lost/BuildingInfo;"))
    private BuildingInfo continuum2$captureBuildingInfo(
            ChunkCoord coord, IDimensionInfo provider, Operation<BuildingInfo> original) {
        BuildingInfo info = original.call(coord, provider);
        if (CompanionConfig.keepLostCitiesQueuedSteps()) {
            LostCityPostTodos.begin(info);
        }
        return info;
    }

    @Inject(method = "generate", at = @At("RETURN"))
    private void continuum2$releaseBuildingInfo(WorldGenRegion region, ChunkAccess chunk, CallbackInfo ci) {
        LostCityPostTodos.end();
    }
}
