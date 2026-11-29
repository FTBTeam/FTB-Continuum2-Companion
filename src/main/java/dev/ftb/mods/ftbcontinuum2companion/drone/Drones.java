package dev.ftb.mods.ftbcontinuum2companion.drone;

import dev.ftb.mods.ftbcontinuum2companion.drone.corrupted.CorruptedMobs;
import dev.ftb.mods.ftbcontinuum2companion.drone.machine.DroneMachines;
import dev.ftb.mods.ftbcontinuum2companion.drone.machine.MachineLeases;
import net.neoforged.bus.api.IEventBus;

public final class Drones {
    private Drones() {}

    public static void init(IEventBus modBus) {
        DroneContent.init(modBus);
        CorruptedMobs.init(modBus);
        MachineLeases.init();
        DroneMachines.initTierBridge();
        DroneCommands.init();
        DroneEvents.init();
        DroneRecipes.init();
        dev.ftb.mods.ftbcontinuum2companion.robot.Robots.init(modBus);
    }
}
