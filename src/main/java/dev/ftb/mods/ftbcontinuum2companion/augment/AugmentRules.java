package dev.ftb.mods.ftbcontinuum2companion.augment;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AugmentRules extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "continuum2/augment_rules";

    private static final Logger LOGGER = LoggerFactory.getLogger(AugmentRules.class);
    private static final Gson GSON = new Gson();

    private static volatile Snapshot current = Snapshot.EMPTY;

    public AugmentRules() {
        super(GSON, DIRECTORY);
    }

    public record Snapshot(
            int version,
            Map<ResourceLocation, List<ResourceLocation>> requiresAny,
            List<List<ResourceLocation>> exclusiveInstalled,
            List<List<ResourceLocation>> exclusiveEnabled,
            Map<ResourceLocation, ResourceLocation> upgrades,
            Set<ResourceLocation> retired) {
        static final Snapshot EMPTY = new Snapshot(0, Map.of(), List.of(), List.of(), Map.of(), Set.of());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        int version = 0;
        Map<ResourceLocation, List<ResourceLocation>> requiresAny = new HashMap<>();
        List<List<ResourceLocation>> exclusiveInstalled = new ArrayList<>();
        List<List<ResourceLocation>> exclusiveEnabled = new ArrayList<>();
        Map<ResourceLocation, ResourceLocation> upgrades = new HashMap<>();
        Set<ResourceLocation> retired = new LinkedHashSet<>();

        List<Map.Entry<ResourceLocation, JsonElement>> sorted = new ArrayList<>(files.entrySet());
        sorted.sort(Map.Entry.comparingByKey(Comparator.comparing(ResourceLocation::toString)));
        for (Map.Entry<ResourceLocation, JsonElement> entry : sorted) {
            try {
                JsonObject json = GsonHelper.convertToJsonObject(
                        entry.getValue(), entry.getKey().toString());
                version = Math.max(version, GsonHelper.getAsInt(json, "version", 0));
                JsonObject any = GsonHelper.getAsJsonObject(json, "requires_any", new JsonObject());
                for (Map.Entry<String, JsonElement> e : any.entrySet()) {
                    requiresAny.put(
                            ResourceLocation.parse(e.getKey()), ids(e.getValue().getAsJsonArray()));
                }
                for (JsonElement group : GsonHelper.getAsJsonArray(json, "exclusive_installed", new JsonArray())) {
                    exclusiveInstalled.add(ids(group.getAsJsonArray()));
                }
                for (JsonElement group : GsonHelper.getAsJsonArray(json, "exclusive_enabled", new JsonArray())) {
                    exclusiveEnabled.add(ids(group.getAsJsonArray()));
                }
                JsonObject up = GsonHelper.getAsJsonObject(json, "upgrades", new JsonObject());
                for (Map.Entry<String, JsonElement> e : up.entrySet()) {
                    upgrades.put(
                            ResourceLocation.parse(e.getKey()),
                            ResourceLocation.parse(e.getValue().getAsString()));
                }
                retired.addAll(ids(GsonHelper.getAsJsonArray(json, "retired", new JsonArray())));
            } catch (RuntimeException e) {
                LOGGER.error("[augments] could not parse augment rules {}: {}", entry.getKey(), e.getMessage());
            }
        }
        current = new Snapshot(
                version,
                Map.copyOf(requiresAny),
                List.copyOf(exclusiveInstalled),
                List.copyOf(exclusiveEnabled),
                Map.copyOf(upgrades),
                Set.copyOf(retired));
        LOGGER.info(
                "[augments] loaded augment rules v{}: {} any-of, {} exclusive groups, {} upgrades, {} retired",
                version,
                requiresAny.size(),
                exclusiveInstalled.size() + exclusiveEnabled.size(),
                upgrades.size(),
                retired.size());
    }

    private static List<ResourceLocation> ids(JsonArray array) {
        List<ResourceLocation> out = new ArrayList<>();
        for (JsonElement e : array) {
            out.add(ResourceLocation.parse(e.getAsString()));
        }
        return List.copyOf(out);
    }

    public static Snapshot get() {
        return current;
    }

    public static Optional<List<ResourceLocation>> exclusiveInstalledGroup(ResourceLocation id) {
        return current.exclusiveInstalled().stream()
                .filter(group -> group.contains(id))
                .findFirst();
    }

    public static Optional<List<ResourceLocation>> exclusiveEnabledGroup(ResourceLocation id) {
        return current.exclusiveEnabled().stream()
                .filter(group -> group.contains(id))
                .findFirst();
    }
}
