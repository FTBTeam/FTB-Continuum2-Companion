package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.integrateddynamics;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import java.util.Objects;
import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.part.PartTypeConnectorOmniDirectional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PartTypeConnectorOmniDirectional.LoadedGroups.class, remap = false)
public abstract class OmniDirectionalGroupsMixin {
    private static final Logger LOGGER = LoggerFactory.getLogger(OmniDirectionalGroupsMixin.class);

    @Inject(method = "addPosition", at = @At("HEAD"), cancellable = true)
    private void continuum2$blockCrossEraGroup(int group, PartPos pos, boolean sendUpdate, CallbackInfo ci) {
        if (!CompanionConfig.integratedDynamicsEraGate()) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        String joiningEra = EraChecks.eraOf(server, pos.getPos().getLevelKey());
        Set<PartPos> existing = ((PartTypeConnectorOmniDirectional.LoadedGroups) (Object) this).getPositions(group);
        if (existing == null) {
            return;
        }
        for (PartPos other : existing) {
            if (other.getPos().getLevelKey().equals(pos.getPos().getLevelKey())) {
                continue;
            }
            if (!Objects.equals(
                    joiningEra, EraChecks.eraOf(server, other.getPos().getLevelKey()))) {
                LOGGER.info(
                        "[era] refused omnidirectional connector at {} into group {}: {} does not match {}",
                        pos.getPos().getBlockPos(),
                        group,
                        pos.getPos().getLevelKey().location(),
                        other.getPos().getLevelKey().location());
                ci.cancel();
                return;
            }
        }
    }
}
