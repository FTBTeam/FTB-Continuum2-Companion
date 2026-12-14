package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.alexscaves;

import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.github.alexmodguy.alexscaves.server.config.BiomeGenerationNoiseCondition", remap = false)
public interface BiomeGenerationConditionAccessor {
    @Accessor("dimensions")
    List<String> continuum2$dimensions();
}
