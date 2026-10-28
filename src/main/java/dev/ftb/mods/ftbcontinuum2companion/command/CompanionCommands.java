package dev.ftb.mods.ftbcontinuum2companion.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.ftb.mods.ftbcontinuum2companion.tori.ToriCommands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class CompanionCommands {
    private CompanionCommands() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(CompanionCommands::register);
    }

    private static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("continuum2")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(EraCommands.build())
                .then(MatterCommands.build())
                .then(TimeVaultCommands.build())
                .then(VerifierCommands.build())
                .then(WorldgenCommands.build())
                .then(ToriCommands.build()));
    }
}
