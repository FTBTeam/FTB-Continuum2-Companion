package dev.ftb.mods.ftbcontinuum2companion.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.ftb.mods.ftbcontinuum2companion.augment.AugmentCommands;
import dev.ftb.mods.ftbcontinuum2companion.tori.ToriCommands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class CompanionCommands {
    private CompanionCommands() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(CompanionCommands::register);
    }

    private static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("continuum2")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(EraCommands.build())
                .then(MatterCommands.build())
                .then(TimeVaultCommands.build())
                .then(VerifierCommands.build())
                .then(WorldgenCommands.build())
                .then(ToriCommands.build())
                .then(dev.ftb.mods.ftbcontinuum2companion.incursion.TemporalPatrols.debugCommands())
                .then(dev.ftb.mods.ftbcontinuum2companion.drone.DroneCommands.build())
                .then(dev.ftb.mods.ftbcontinuum2companion.virus.MachineVirus.debugCommands());
        if (ModList.get().isLoaded("oritech")) {
            root.then(AugmentCommands.build());
        }
        if (ModList.get().isLoaded("lostcities")) {
            root.then(RailCommands.build());
        }
        if (ModList.get().isLoaded("directorscamera")) {
            root.then(CutsceneCommands.build());
        }
        dispatcher.register(root);
    }
}
