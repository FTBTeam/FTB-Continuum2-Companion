package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.alexscaves;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.compat.alexscaves.AlexsCavesBiomeSource;
import dev.ftb.mods.ftbcontinuum2companion.compat.alexscaves.AlexsCavesDimensions;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MultiNoiseBiomeSource.class, priority = 1500)
public abstract class MultiNoiseBiomeSourceMixin implements AlexsCavesBiomeSource {
    @Unique
    private volatile ResourceKey<Level> continuum2$dimension;

    @Unique
    private volatile long continuum2$seed;

    @Override
    public void continuum2$bindLevel(ResourceKey<Level> dimension, long seed) {
        continuum2$seed = seed;
        continuum2$dimension = dimension;
    }

    @Inject(
            method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
            at = @At("HEAD"),
            cancellable = true)
    private void continuum2$alexsCavesOutsideOverworld(
            int x, int y, int z, Climate.Sampler sampler, CallbackInfoReturnable<Holder<Biome>> cir) {
        Holder<Biome> biome = AlexsCavesDimensions.pick(continuum2$dimension, continuum2$seed, x, y, z, sampler);
        if (biome != null) {
            cir.setReturnValue(biome);
        }
    }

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
