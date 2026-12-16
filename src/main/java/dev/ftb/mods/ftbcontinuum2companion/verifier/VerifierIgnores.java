package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VerifierIgnores extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "verifier_ignore";

    private static final Logger LOGGER = LoggerFactory.getLogger(VerifierIgnores.class);
    private static final Gson GSON = new Gson();

    private static volatile Set<String> namespaces = Set.of();
    private static volatile Set<ResourceLocation> items = Set.of();
    private static volatile List<Pattern> pathPatterns = List.of();
    private static volatile Map<String, List<Pattern>> namespacePatterns = Map.of();
    private static volatile List<TagKey<Item>> itemTags = List.of();
    private static volatile Set<ResourceLocation> recipeTypes = Set.of();
    private static volatile List<Pattern> recipeIdPatterns = List.of();
    private static volatile Set<ResourceLocation> expectedUnreadableTypes = Set.of();

    public VerifierIgnores() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        files = VerifierFiles.withPackFiles(DIRECTORY, files);
        Set<String> parsedNamespaces = new HashSet<>();
        Set<ResourceLocation> parsedItems = new HashSet<>();
        List<Pattern> parsedPatterns = new ArrayList<>();
        Map<String, List<Pattern>> parsedNsPatterns = new HashMap<>();
        List<TagKey<Item>> parsedTags = new ArrayList<>();
        Set<ResourceLocation> parsedRecipeTypes = new HashSet<>();
        List<Pattern> parsedRecipeIds = new ArrayList<>();
        Set<ResourceLocation> parsedExpected = new HashSet<>();

        files.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(ResourceLocation::toString)))
                .forEach(entry -> IgnoreSet.CODEC
                        .parse(JsonOps.INSTANCE, entry.getValue())
                        .resultOrPartial(error ->
                                LOGGER.error("[verifier] could not parse ignore set {}: {}", entry.getKey(), error))
                        .ifPresent(set -> {
                            parsedNamespaces.addAll(set.namespaces());
                            parsedItems.addAll(set.items());
                            parsedRecipeTypes.addAll(set.recipeTypes());
                            parsedExpected.addAll(set.expectedUnreadableTypes());
                            for (ResourceLocation tag : set.itemTags()) {
                                parsedTags.add(TagKey.create(Registries.ITEM, tag));
                            }
                            for (String regex : set.pathPatterns()) {
                                compile(entry.getKey(), regex).ifPresent(parsedPatterns::add);
                            }
                            for (String regex : set.recipeIdPatterns()) {
                                compile(entry.getKey(), regex).ifPresent(parsedRecipeIds::add);
                            }
                            set.namespacePatterns().forEach((ns, regexes) -> {
                                for (String regex : regexes) {
                                    compile(entry.getKey(), regex)
                                            .ifPresent(p -> parsedNsPatterns
                                                    .computeIfAbsent(ns, k -> new ArrayList<>())
                                                    .add(p));
                                }
                            });
                        }));

        namespaces = Set.copyOf(parsedNamespaces);
        items = Set.copyOf(parsedItems);
        pathPatterns = List.copyOf(parsedPatterns);
        namespacePatterns = Map.copyOf(parsedNsPatterns);
        itemTags = List.copyOf(parsedTags);
        recipeTypes = Set.copyOf(parsedRecipeTypes);
        recipeIdPatterns = List.copyOf(parsedRecipeIds);
        expectedUnreadableTypes = Set.copyOf(parsedExpected);
        LOGGER.info(
                "[verifier] loaded ignore rules: {} namespaces, {} items, {} tags, {} path patterns, {} scoped patterns, {} recipe types",
                namespaces.size(),
                items.size(),
                itemTags.size(),
                pathPatterns.size(),
                namespacePatterns.size(),
                recipeTypes.size() + recipeIdPatterns.size());
    }

    public static boolean ignored(Node node) {
        ResourceLocation id = node.id();
        if (namespaces.contains(id.getNamespace()) || items.contains(id)) {
            return true;
        }
        for (Pattern pattern : pathPatterns) {
            if (pattern.matcher(id.getPath()).find()) {
                return true;
            }
        }
        for (Pattern pattern : namespacePatterns.getOrDefault(id.getNamespace(), List.of())) {
            if (pattern.matcher(id.getPath()).find()) {
                return true;
            }
        }
        return node.kind() == Node.Kind.ITEM && !itemTags.isEmpty() && taggedIgnored(id);
    }

    private static boolean taggedIgnored(ResourceLocation id) {
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null) {
            return false;
        }
        for (TagKey<Item> tag : itemTags) {
            if (item.builtInRegistryHolder().is(tag)) {
                return true;
            }
        }
        return false;
    }

    private static java.util.Optional<Pattern> compile(ResourceLocation file, String regex) {
        try {
            return java.util.Optional.of(Pattern.compile(regex));
        } catch (PatternSyntaxException e) {
            LOGGER.error("[verifier] ignore set {} has a bad pattern {}: {}", file, regex, e.getMessage());
            return java.util.Optional.empty();
        }
    }

    public static boolean ignoredRecipeType(ResourceLocation type) {
        return recipeTypes.contains(type);
    }

    public static boolean ignoredRecipeId(ResourceLocation id) {
        if (recipeIdPatterns.isEmpty()) {
            return false;
        }
        String text = id.toString();
        for (Pattern pattern : recipeIdPatterns) {
            if (pattern.matcher(text).find()) {
                return true;
            }
        }
        return false;
    }

    public static boolean expectedUnreadableType(ResourceLocation type) {
        return expectedUnreadableTypes.contains(type);
    }

    public static int namespaceCount() {
        return namespaces.size();
    }
}
