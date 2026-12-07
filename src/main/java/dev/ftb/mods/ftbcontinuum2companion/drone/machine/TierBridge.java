package dev.ftb.mods.ftbcontinuum2companion.drone.machine;

import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.machines.components.EnergyComponent;
import com.breakinblocks.mienergytiers.api.MIEnergyTiersApi;
import net.minecraft.world.level.block.entity.BlockEntity;

final class TierBridge {
    private TierBridge() {}

    static void init() {
        MIEnergyTiersApi.registerTierOverride(
                (machine, installed) -> MachineLeases.voltage(machine) ? DroneMachines.oneAbove(installed) : null);
    }

    static long supply(BlockEntity machine, EnergyComponent target, long eu, CableTier tier) {
        return MIEnergyTiersApi.supply(machine, target, eu, tier);
    }
}
