package dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class TeamSpaceCommands {
    private TeamSpaceCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher()
                .register(Commands.literal("cyberspace")
                        .then(Commands.literal("reset")
                                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                        .executes(TeamSpaceCommands::reset)))
                        .then(Commands.literal("claim")
                                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                        .executes(TeamSpaceCommands::claim))));
    }

    private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Set<UUID> done = new HashSet<>();
        int count = 0;
        for (GameProfile profile : GameProfileArgument.getGameProfiles(context, "player")) {
            if (!done.add(TeamSpaces.key(profile.getId()))) {
                continue;
            }
            Component name = Component.literal(profile.getName());
            if (TeamSpaces.reset(source.getServer(), profile.getId())) {
                source.sendSuccess(() -> Component.translatable("continuum2.cyberspace.reset", name), true);
                count++;
            } else {
                source.sendFailure(Component.translatable("continuum2.cyberspace.reset.none", name));
            }
        }
        return count;
    }

    private static int claim(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        int count = 0;
        for (GameProfile profile : GameProfileArgument.getGameProfiles(context, "player")) {
            Component name = Component.literal(profile.getName());
            switch (TeamSpaces.claim(source.getServer(), profile.getId())) {
                case DONE -> {
                    source.sendSuccess(() -> Component.translatable("continuum2.cyberspace.claim", name), true);
                    count++;
                }
                case NO_TEAM -> source.sendFailure(Component.translatable("continuum2.cyberspace.claim.no_team", name));
                case NO_AREA -> source.sendFailure(Component.translatable("continuum2.cyberspace.claim.none", name));
            }
        }
        return count;
    }
}
