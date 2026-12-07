package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.projectvibrantjourneys;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.orderedchaos.projectvibrantjourneys.common.world.features.RocksGroundcoverFeature", remap = false)
public abstract class RocksGroundcoverAvoidMixin {
    @Unique
    private static final TagKey<Block> CONTINUUM2$AVOID =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("ftb", "rocks_avoid"));

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void continuum2$skipAvoided(FeaturePlaceContext<?> context, CallbackInfoReturnable<Boolean> cir) {
        if (context.level().getBlockState(context.origin()).is(CONTINUUM2$AVOID)) {
            cir.setReturnValue(false);
        }
    }
}
