package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.excessiveutilities;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
        targets = "dev.aaronhowser.mods.excessive_utilities.handler.division_sigil.DivisionSigilActivation",
        remap = false)
public abstract class DivisionSigilActivationMixin {
    @Inject(method = "checkActivationBiome", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void continuum2$allowEraDimensions(
            ServerLevel level, BlockPos pos, @Coerce Object result, CallbackInfo ci) {
        if (CompanionConfig.divisionRitualDimensions()
                .contains(level.dimension().location().toString())) {
            ci.cancel();
        }
    }
}
