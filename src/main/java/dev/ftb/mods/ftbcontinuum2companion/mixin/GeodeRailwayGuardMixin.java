package dev.ftb.mods.ftbcontinuum2companion.mixin;

import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailwayGuard;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.GeodeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.GeodeConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GeodeFeature.class)
public abstract class GeodeRailwayGuardMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void continuum2$keepOutOfRailways(
            FeaturePlaceContext<GeodeConfiguration> context, CallbackInfoReturnable<Boolean> cir) {
        if (LostCityRailwayGuard.crossesRailway(
                context.level(),
                context.origin(),
                Math.max(-context.config().minGenOffset, context.config().maxGenOffset) + 1)) {
            cir.setReturnValue(false);
        }
    }
}
