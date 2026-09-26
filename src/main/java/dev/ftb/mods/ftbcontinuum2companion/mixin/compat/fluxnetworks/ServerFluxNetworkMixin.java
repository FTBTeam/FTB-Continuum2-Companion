package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.fluxnetworks;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sonar.fluxnetworks.common.connection.ServerFluxNetwork;
import sonar.fluxnetworks.common.device.TileFluxDevice;

@Mixin(value = ServerFluxNetwork.class, remap = false)
public abstract class ServerFluxNetworkMixin {
    private static final Logger LOGGER = LoggerFactory.getLogger(ServerFluxNetworkMixin.class);
    private static final int ANY_LOGIC_TYPE = 0;

    @Inject(method = "enqueueConnectionAddition", at = @At("HEAD"), cancellable = true)
    private void continuum2$blockCrossEraDevice(TileFluxDevice device, CallbackInfoReturnable<Boolean> cir) {
        if (!CompanionConfig.fluxNetworksEraGate() || device == null || device.getLevel() == null) {
            return;
        }
        for (TileFluxDevice other : ((ServerFluxNetwork) (Object) this).getLogicalDevices(ANY_LOGIC_TYPE)) {
            if (other == null || other.getLevel() == null) {
                continue;
            }
            if (!EraChecks.wirelessEnergyAllowed(
                    device.getLevel(), other.getLevel().dimension())) {
                LOGGER.info(
                        "[era] refused flux device at {} joining network {}: {} cannot reach {}",
                        device.getBlockPos(),
                        device.getNetworkID(),
                        device.getLevel().dimension().location(),
                        other.getLevel().dimension().location());
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
