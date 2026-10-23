package dev.ftb.mods.ftbcontinuum2companion.variant;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VariantDefinitions extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "continuum2/variant";

    private static final Logger LOGGER = LoggerFactory.getLogger(VariantDefinitions.class);
    private static final Gson GSON = new Gson();

    private static volatile Map<ResourceLocation, VariantDefinition> definitions = Map.of();

    private final HolderLookup.Provider registries;

    public VariantDefinitions(HolderLookup.Provider registries) {
        super(GSON, DIRECTORY);
        this.registries = registries;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
        Map<ResourceLocation, VariantDefinition> parsed = new LinkedHashMap<>();
        files.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(ResourceLocation::toString)))
                .forEach(entry -> VariantDefinition.CODEC
                        .parse(ops, entry.getValue())
                        .resultOrPartial(error ->
                                LOGGER.error("[variants] could not parse variant {}: {}", entry.getKey(), error))
                        .map(definition -> capOffers(entry.getKey(), definition))
                        .ifPresent(definition -> parsed.put(entry.getKey(), definition)));
        definitions = Map.copyOf(parsed);
        LOGGER.info("[variants] loaded {} variant(s): {}", parsed.size(), parsed.keySet());
    }

    private static VariantDefinition capOffers(ResourceLocation id, VariantDefinition definition) {
        if (definition.offers().size() <= VariantDefinition.MAX_OFFERS) {
            return definition;
        }
        LOGGER.warn(
                "[variants] {} lists {} offers but FTB Economy holds at most {} per shop; the rest are dropped",
                id,
                definition.offers().size(),
                VariantDefinition.MAX_OFFERS);
        List<VariantDefinition.Offer> kept = definition.offers().subList(0, VariantDefinition.MAX_OFFERS);
        return new VariantDefinition(
                definition.shop(),
                definition.name(),
                definition.icon(),
                definition.chrononCost(),
                definition.stage(),
                List.copyOf(kept));
    }

    public static Map<ResourceLocation, VariantDefinition> all() {
        return definitions;
    }

    public static Optional<VariantDefinition> get(ResourceLocation id) {
        return Optional.ofNullable(definitions.get(id));
    }
}
