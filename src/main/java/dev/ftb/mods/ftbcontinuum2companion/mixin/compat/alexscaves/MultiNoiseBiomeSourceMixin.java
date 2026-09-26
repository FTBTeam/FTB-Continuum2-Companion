package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.alexscaves;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MultiNoiseBiomeSource.class, priority = 1500)
public abstract class MultiNoiseBiomeSourceMixin {
    @WrapOperation(
            method = "setLastSampledDimension",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/github/alexmodguy/alexscaves/server/level/biome/ACWorldSeedHolder;setDimension(Lnet/minecraft/resources/ResourceKey;)V",
                            remap = false),
            remap = false,
            require = 0)
    private void continuum2$skipRedundantDimensionPush(ResourceKey<Level> dimension, Operation<Void> original) {
        if (AcWorldSeedHolderAccessor.continuum2$threadDimension().get() != dimension) {
            original.call(dimension);
        }
    }

    @WrapOperation(
            method = "setLastSampledSeed",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/github/alexmodguy/alexscaves/server/level/biome/ACWorldSeedHolder;setSeed(J)V",
                            remap = false),
            remap = false,
            require = 0)
    private void continuum2$skipRedundantSeedPush(long seed, Operation<Void> original) {
        if (AcWorldSeedHolderAccessor.continuum2$worldSeed() != seed) {
            original.call(seed);
        }
    }
}
