package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.excessiveutilities;

import dev.aaronhowser.mods.excessive_utilities.block_entity.WirelessFeBatteryBlockEntity;
import dev.aaronhowser.mods.excessive_utilities.handler.wireless_fe.WirelessFeNetwork;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WirelessFeNetwork.class, remap = false)
public abstract class WirelessFeNetworkMixin {
    @Inject(method = "addBattery", at = @At("HEAD"), cancellable = true)
    private void continuum2$blockEarlyEraBattery(WirelessFeBatteryBlockEntity battery,
                                                 CallbackInfoReturnable<Boolean> cir) {
        if (!CompanionConfig.excessiveUtilitiesEraGate() || battery == null) {
            return;
        }
        if (!EraChecks.wirelessEnergyEraAllowed(battery.getLevel())) {
            cir.setReturnValue(false);
        }
    }
}
