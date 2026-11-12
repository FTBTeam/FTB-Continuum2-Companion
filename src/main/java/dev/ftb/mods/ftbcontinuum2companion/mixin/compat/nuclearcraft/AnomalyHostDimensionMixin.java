package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nuclearcraft;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "igentuman.nc.world.anomaly.AnomalySpawnManager", remap = false)
public class AnomalyHostDimensionMixin {
    @Unique
    private static final ResourceLocation continuum2$WASTELAND =
            ResourceLocation.fromNamespaceAndPath("nuclearcraft", "wasteland");

    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Ljava/lang/Object;equals(Ljava/lang/Object;)Z"))
    private static boolean continuum2$alsoHostDimensions(
            Object dimension, Object wasteland, Operation<Boolean> original) {
        return original.call(dimension, wasteland)
                || (dimension instanceof ResourceKey<?> key
                        && CompanionConfig.anomalyHostDimensions()
                                .contains(key.location().toString()));
    }

    @WrapOperation(
            method = "trySpawn",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerLevel;hasChunkAt(Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean continuum2$onlyInWastelandBiome(
            ServerLevel level, BlockPos column, Operation<Boolean> original) {
        if (!original.call(level, column)) {
            return false;
        }
        if (level.dimension().location().equals(continuum2$WASTELAND)) {
            return true;
        }
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ());
        return level.getBiome(new BlockPos(column.getX(), surface, column.getZ()))
                .is(continuum2$WASTELAND);
    }
}
