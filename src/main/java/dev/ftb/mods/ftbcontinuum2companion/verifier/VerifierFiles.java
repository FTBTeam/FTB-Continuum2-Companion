package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VerifierFiles {
    private static final Logger LOGGER = LoggerFactory.getLogger(VerifierFiles.class);
    private static final String EXTENSION = ".json";

    private VerifierFiles() {}

    public static Path root() {
        return FMLPaths.GAMEDIR.get().resolve("metadata").resolve("verifier");
    }

    public static Map<ResourceLocation, JsonElement> withPackFiles(
            String directory, Map<ResourceLocation, JsonElement> files) {
        Path base = root().resolve(directory);
        if (!Files.isDirectory(base)) {
            return files;
        }
        Map<ResourceLocation, JsonElement> merged = new HashMap<>(files);
        List<Path> found;
        try (Stream<Path> walk = Files.walk(base)) {
            found = walk.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(EXTENSION))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            LOGGER.error("[verifier] could not list {}", base, e);
            return files;
        }
        int loaded = 0;
        for (Path path : found) {
            Path relative = base.relativize(path);
            if (relative.getNameCount() < 2) {
                LOGGER.warn("[verifier] {} needs a namespace folder under {}", path, base);
                continue;
            }
            String namespace = relative.getName(0).toString();
            String name =
                    relative.subpath(1, relative.getNameCount()).toString().replace('\\', '/');
            name = name.substring(0, name.length() - EXTENSION.length());
            ResourceLocation id = ResourceLocation.tryBuild(namespace, name);
            if (id == null) {
                LOGGER.warn("[verifier] {} is not a valid resource location", path);
                continue;
            }
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                merged.put(id, JsonParser.parseReader(reader));
                loaded++;
            } catch (IOException | RuntimeException e) {
                LOGGER.error("[verifier] could not read {}", path, e);
            }
        }
        LOGGER.info("[verifier] read {} {} file(s) from {}", loaded, directory, base);
        return merged;
    }
}
