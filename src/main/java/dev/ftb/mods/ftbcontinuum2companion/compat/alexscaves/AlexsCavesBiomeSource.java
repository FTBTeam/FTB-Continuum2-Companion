package dev.ftb.mods.ftbcontinuum2companion.compat.alexscaves;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public interface AlexsCavesBiomeSource {
    void continuum2$bindLevel(ResourceKey<Level> dimension, long seed);
}
