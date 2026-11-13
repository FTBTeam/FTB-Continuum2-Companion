package dev.ftb.mods.ftbcontinuum2companion.mixin;

import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailwayGuard;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LakeFeature.class)
public abstract class LakeRailwayGuardMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void continuum2$keepOutOfRailways(
            FeaturePlaceContext<LakeFeature.Configuration> context, CallbackInfoReturnable<Boolean> cir) {
        if (LostCityRailwayGuard.crossesRailway(context.level(), context.origin(), 9)) {
            cir.setReturnValue(false);
        }
    }
}
