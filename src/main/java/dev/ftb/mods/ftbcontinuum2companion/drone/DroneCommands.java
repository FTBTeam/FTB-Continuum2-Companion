package dev.ftb.mods.ftbcontinuum2companion.drone;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.ftb.mods.ftbcontinuum2companion.drone.machine.MachineLeases;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

final class DroneCommands {
    private DroneCommands() {}

    static void init() {
        NeoForge.EVENT_BUS.addListener(DroneCommands::onCommands);
    }

    private static void onCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("drones")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("lease")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .then(Commands.literal("speed")
                                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.0, 16.0))
                                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                                        .executes(ctx -> lease(ctx, MachineLeases.Kind.SPEED)))))
                                .then(Commands.literal("output")
                                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.0, 1.0))
                                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                                        .executes(ctx -> lease(ctx, MachineLeases.Kind.EXTRA_OUTPUT)))))
                                .then(Commands.literal("clear").executes(DroneCommands::clear)))));
    }

    private static int lease(CommandContext<CommandSourceStack> ctx, MachineLeases.Kind kind) {
        BlockPos pos = BlockPosArgument.getBlockPos(ctx, "pos");
        double value = DoubleArgumentType.getDouble(ctx, "value");
        int seconds = IntegerArgumentType.getInteger(ctx, "seconds");
        MachineLeases.renew(ctx.getSource().getLevel(), pos, kind, value, seconds * 20);
        ctx.getSource()
                .sendSuccess(
                        () -> Component.translatable(
                                "commands.continuum2.drones.lease", kind.name(), value, pos.toShortString(), seconds),
                        true);
        return 1;
    }

    private static int clear(CommandContext<CommandSourceStack> ctx) {
        BlockPos pos = BlockPosArgument.getBlockPos(ctx, "pos");
        MachineLeases.clear(ctx.getSource().getLevel(), pos);
        ctx.getSource()
                .sendSuccess(
                        () -> Component.translatable("commands.continuum2.drones.lease_cleared", pos.toShortString()),
                        true);
        return 1;
    }
}
