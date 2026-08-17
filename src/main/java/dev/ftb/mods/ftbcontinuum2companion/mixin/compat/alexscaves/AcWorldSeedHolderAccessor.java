package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.alexscaves;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.github.alexmodguy.alexscaves.server.level.biome.ACWorldSeedHolder", remap = false)
public interface AcWorldSeedHolderAccessor {
    @Accessor("threadDimension")
    static ThreadLocal<?> continuum2$threadDimension() {
        throw new AssertionError();
    }

    @Accessor("worldSeed")
    static long continuum2$worldSeed() {
        throw new AssertionError();
    }
}
