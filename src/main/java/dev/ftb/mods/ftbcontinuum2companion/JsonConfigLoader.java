package dev.ftb.mods.ftbcontinuum2companion;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;

import net.neoforged.fml.loading.FMLPaths;

import org.slf4j.Logger;

public final class JsonConfigLoader {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private JsonConfigLoader() {
    }

    @Nullable
    public static <T extends JsonElement> T loadOrCreate(Logger logger, String prefix, String fileName,
                                                         Supplier<? extends JsonElement> defaults, Class<T> type) {
        Path path = FMLPaths.CONFIGDIR.get().resolve(fileName);
        try {
            if (Files.notExists(path)) {
                Files.writeString(path, GSON.toJson(defaults.get()));
                logger.info("{} created default config at {}", prefix, path);
            }
            return GSON.fromJson(Files.readString(path), type);
        } catch (IOException | RuntimeException e) {
            logger.warn("{} could not read config {}", prefix, path, e);
            return null;
        }
    }
}
