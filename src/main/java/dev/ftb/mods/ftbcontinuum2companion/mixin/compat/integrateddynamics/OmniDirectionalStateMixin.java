package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.integrateddynamics;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.cyclops.cyclopscore.datastructure.DimPos;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.api.path.IPathElement;
import org.cyclops.integrateddynamics.part.PartTypeConnectorOmniDirectional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PartTypeConnectorOmniDirectional.State.class, remap = false)
public abstract class OmniDirectionalStateMixin {
    @WrapOperation(
            method = "getReachableElements",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lorg/cyclops/integrateddynamics/part/PartTypeConnectorOmniDirectional$LoadedGroups;getPositions(I)Ljava/util/Set;"))
    private Set<PartPos> continuum2$hideCrossEraPositions(
            PartTypeConnectorOmniDirectional.LoadedGroups groups, int groupId, Operation<Set<PartPos>> original) {
        Set<PartPos> positions = original.call(groups, groupId);
        if (!CompanionConfig.integratedDynamicsEraGate() || positions.isEmpty()) {
            return positions;
        }
        DimPos self = ((IPathElement) this).getPosition();
        if (self == null) {
            return positions;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        String era = EraChecks.eraOf(server, self.getLevelKey());
        Set<PartPos> reachable = new LinkedHashSet<>();
        for (PartPos other : positions) {
            if (Objects.equals(era, EraChecks.eraOf(server, other.getPos().getLevelKey()))) {
                reachable.add(other);
            }
        }
        return reachable;
    }
}
