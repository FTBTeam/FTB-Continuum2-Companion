package dev.ftb.mods.ftbcontinuum2companion.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class CommandIo {
    static final String WRITE_FAILED_KEY = "commands.continuum2.io.write_failed";

    private CommandIo() {
    }

    interface TsvBody {
        int write(BufferedWriter out) throws IOException;
    }

    static int writeTsv(CommandSourceStack source, Path file, TsvBody body) {
        try (BufferedWriter out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            return body.write(out);
        } catch (IOException e) {
            source.sendFailure(Component.translatable(WRITE_FAILED_KEY, file.toString(), e.getMessage()));
            return -1;
        }
    }

    static Optional<ItemStack> heldItem(CommandSourceStack source, String failureKey) throws CommandSyntaxException {
        ItemStack stack = source.getPlayerOrException().getMainHandItem();
        if (stack.isEmpty()) {
            source.sendFailure(Component.translatable(failureKey));
            return Optional.empty();
        }
        return Optional.of(stack);
    }
}
