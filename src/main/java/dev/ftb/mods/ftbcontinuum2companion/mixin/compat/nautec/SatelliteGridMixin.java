package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nautec;

import com.breakinblocks.nautec.content.resonance.NetworkBattery;
import com.breakinblocks.nautec.content.resonance.ResonanceNodeBlockEntity;
import com.breakinblocks.nautec.content.resonance.SatelliteArrayBlockEntity;
import com.breakinblocks.nautec.content.resonance.SatelliteGrid;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.compat.nautec.NautecEraZones;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SatelliteGrid.class, remap = false)
public abstract class SatelliteGridMixin {
    @WrapOperation(
            method = "onServerTick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/breakinblocks/nautec/content/resonance/SatelliteGrid;transfer(Ljava/util/List;Ljava/util/List;Ljava/util/List;Ljava/util/List;JLjava/util/Map;)V"))
    private static void continuum2$transferPerEra(
            List<SatelliteArrayBlockEntity> arrays,
            List<ResonanceNodeBlockEntity> nodes,
            List<NetworkBattery> batteries,
            List<ServerPlayer> players,
            long tick,
            Map<UUID, Integer> charmDelivered,
            Operation<Void> original) {
        if (!NautecEraZones.active()) {
            original.call(arrays, nodes, batteries, players, tick, charmDelivered);
            return;
        }
        for (NautecEraZones.Zone zone : NautecEraZones.energyZones(arrays, nodes, batteries, players)) {
            original.call(zone.arrays(), zone.nodes(), zone.batteries(), zone.players(), tick, charmDelivered);
        }
    }
}
