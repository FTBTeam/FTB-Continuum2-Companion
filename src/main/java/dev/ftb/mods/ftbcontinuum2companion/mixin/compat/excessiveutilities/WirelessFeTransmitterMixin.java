package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.excessiveutilities;

import dev.aaronhowser.mods.excessive_utilities.block_entity.WirelessFeTransmitterBlockEntity;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;

import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WirelessFeTransmitterBlockEntity.class, remap = false)
public abstract class WirelessFeTransmitterMixin {
    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
    private void continuum2$blockEarlyEraTransmitter(ServerLevel level, CallbackInfo ci) {
        if (!CompanionConfig.excessiveUtilitiesEraGate()) {
            return;
        }
        if (!EraChecks.wirelessEnergyEraAllowed(level)) {
            ci.cancel();
        }
    }

    @Inject(method = "recalculateDestinationCache", at = @At("HEAD"), cancellable = true)
    private void continuum2$clearEarlyEraDestinations(ServerLevel level, CallbackInfo ci) {
        if (!CompanionConfig.excessiveUtilitiesEraGate()) {
            return;
        }
        if (!EraChecks.wirelessEnergyEraAllowed(level)) {
            ci.cancel();
        }
    }
}
