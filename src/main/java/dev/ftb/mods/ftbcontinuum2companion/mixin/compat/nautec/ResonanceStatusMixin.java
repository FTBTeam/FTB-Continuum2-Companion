package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nautec;

import com.breakinblocks.nautec.content.resonance.ResonanceNodeBlockEntity;
import com.breakinblocks.nautec.content.resonance.SatelliteArrayBlockEntity;
import com.breakinblocks.nautec.content.resonance.SatelliteGrid;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.compat.nautec.NautecEraZones;
import java.util.UUID;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
        value = {ResonanceNodeBlockEntity.class, SatelliteArrayBlockEntity.class},
        remap = false)
public abstract class ResonanceStatusMixin {
    @WrapOperation(
            method = "serverTick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/breakinblocks/nautec/content/resonance/SatelliteGrid;link(Ljava/util/UUID;J)Lcom/breakinblocks/nautec/content/resonance/SatelliteGrid$Link;"))
    private SatelliteGrid.Link continuum2$linkInEra(UUID network, long tick, Operation<SatelliteGrid.Link> original) {
        return NautecEraZones.linkInZone(
                ((BlockEntity) (Object) this).getLevel(), network, original.call(network, tick));
    }
}
