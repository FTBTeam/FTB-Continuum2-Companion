package dev.ftb.mods.ftbcontinuum2companion.command;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.server.MinecraftServer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DebugLog {
    public static final String FILE_NAME = "continuum2_debug.log";

    private static final Logger LOGGER = LoggerFactory.getLogger(DebugLog.class);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private DebugLog() {
    }

    public static Path file(MinecraftServer server) {
        return server.getServerDirectory().resolve("logs").resolve(FILE_NAME);
    }

    public static boolean append(MinecraftServer server, String heading, List<String> body) {
        Path file = file(server);
        List<String> lines = new ArrayList<>(body.size() + 2);
        lines.add("[" + LocalDateTime.now().format(STAMP) + "] " + heading);
        lines.addAll(body);
        lines.add("");

        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return true;
        } catch (IOException e) {
            LOGGER.error("[debug] could not write {}: {}", file, e.toString());
            return false;
        }
    }
}
