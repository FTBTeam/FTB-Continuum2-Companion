package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nuclearcraft;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerChunkCache;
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
        // hasChunkAt can be true while a FULL ticket is still generating its chunk.
        int x = column.getX();
        int z = column.getZ();
        ServerChunkCache chunks = level.getChunkSource();
        if (!original.call(level, column) || chunks.getChunkNow(x >> 4, z >> 4) == null) {
            return false;
        }
        if (level.dimension().location().equals(continuum2$WASTELAND)) {
            return true;
        }
        // At a chunk edge the biome zoomer can sample the neighboring quart cell.
        for (int cx = (x - 2) >> 4; cx <= (x + 2) >> 4; cx++) {
            for (int cz = (z - 2) >> 4; cz <= (z + 2) >> 4; cz++) {
                if (chunks.getChunkNow(cx, cz) == null) {
                    return false;
                }
            }
        }
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        return level.getBiome(new BlockPos(x, surface, z)).is(continuum2$WASTELAND);
    }
}
