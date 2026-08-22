package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VerifierMachines extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "verifier_machines";

    private static final Logger LOGGER = LoggerFactory.getLogger(VerifierMachines.class);
    private static final Gson GSON = new Gson();

    private static volatile Map<ResourceLocation, Set<Node>> byType = Map.of();

    public VerifierMachines() {
        super(GSON, DIRECTORY);
    }

    public static Set<Node> machinesFor(ResourceLocation typeId) {
        return byType.getOrDefault(typeId, Set.of());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, Set<Node>> parsed = new HashMap<>();
        int missing = 0;

        for (Map.Entry<ResourceLocation, JsonElement> file : files.entrySet().stream()
            .sorted(Map.Entry.comparingByKey(Comparator.comparing(ResourceLocation::toString))).toList()) {
            MachineSet set = MachineSet.CODEC.parse(JsonOps.INSTANCE, file.getValue())
                .resultOrPartial(error -> LOGGER.error("[verifier] could not parse machine set {}: {}",
                    file.getKey(), error))
                .orElse(null);
            if (set == null) {
                continue;
            }
            for (Map.Entry<String, List<ResourceLocation>> entry : set.machines().entrySet()) {
                ResourceLocation typeId = ResourceLocation.tryParse(entry.getKey());
                if (typeId == null) {
                    LOGGER.error("[verifier] machine set {} has an unparseable recipe type {}",
                        file.getKey(), entry.getKey());
                    continue;
                }
                Set<Node> nodes = parsed.computeIfAbsent(typeId, k -> new LinkedHashSet<>());
                for (ResourceLocation itemId : entry.getValue()) {
                    Item item = BuiltInRegistries.ITEM.getOptional(itemId).orElse(null);
                    if (item == null) {
                        missing++;
                        continue;
                    }
                    nodes.add(Node.of(item));
                }
            }
        }

        parsed.values().removeIf(Set::isEmpty);
        byType = Map.copyOf(parsed);
        LOGGER.info("[verifier] loaded machine requirements for {} recipe types ({} listed machines are not registered)",
            byType.size(), missing);
    }
}
