package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.ae2;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "appeng.server.services.compass.CompassRegion", remap = false)
public abstract class CompassRegionFloorMixin {
    @ModifyVariable(method = "get", at = @At("STORE"), ordinal = 0)
    private static int continuum2$floorRegionX(int regionX, @Local(argsOnly = true) ChunkPos chunkPos) {
        return Math.floorDiv(chunkPos.x, 1024);
    }

    @ModifyVariable(method = "get", at = @At("STORE"), ordinal = 1)
    private static int continuum2$floorRegionZ(int regionZ, @Local(argsOnly = true) ChunkPos chunkPos) {
        return Math.floorDiv(chunkPos.z, 1024);
    }
}
