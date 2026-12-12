package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.alexscaves;

import com.github.alexmodguy.alexscaves.server.config.BiomeGenerationConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.chaosthedude.naturescompass.util.BiomeUtils", remap = false)
public abstract class CompassCaveDimensionsMixin {
    @Inject(method = "getGeneratingDimensionKeys", at = @At("HEAD"), cancellable = true)
    private static void continuum2$listInjectedCaves(
            ServerLevel level, Biome biome, CallbackInfoReturnable<List<ResourceLocation>> cir) {
        var key = level.registryAccess().registryOrThrow(Registries.BIOME).getResourceKey(biome);
        if (key.isEmpty() || !key.get().location().getNamespace().equals("alexscaves")) {
            return;
        }
        var condition = BiomeGenerationConfig.getBiomesSnapshot().get(key.get());
        if (condition == null) {
            return;
        }
        var allowed = ((BiomeGenerationConditionAccessor) condition).continuum2$dimensions();
        List<ResourceLocation> matches = new ArrayList<>();
        for (ServerLevel candidate : level.getServer().getAllLevels()) {
            var dimension = candidate.dimension().location();
            if (candidate.getChunkSource().getGenerator().getBiomeSource() instanceof MultiNoiseBiomeSource
                    && (allowed == null || allowed.isEmpty() || allowed.contains(dimension.toString()))) {
                matches.add(dimension);
            }
        }
        cir.setReturnValue(matches);
    }
}
