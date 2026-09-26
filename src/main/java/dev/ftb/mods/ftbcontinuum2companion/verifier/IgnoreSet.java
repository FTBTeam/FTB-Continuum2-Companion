package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

public record IgnoreSet(
        String reason,
        List<String> namespaces,
        List<ResourceLocation> items,
        List<ResourceLocation> itemTags,
        List<String> pathPatterns,
        Map<String, List<String>> namespacePatterns,
        List<ResourceLocation> recipeTypes,
        List<String> recipeIdPatterns,
        List<ResourceLocation> expectedUnreadableTypes) {
    public static final Codec<IgnoreSet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.optionalFieldOf("reason", "").forGetter(IgnoreSet::reason),
                    Codec.STRING
                            .listOf()
                            .optionalFieldOf("namespaces", List.of())
                            .forGetter(IgnoreSet::namespaces),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("items", List.of())
                            .forGetter(IgnoreSet::items),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("item_tags", List.of())
                            .forGetter(IgnoreSet::itemTags),
                    Codec.STRING
                            .listOf()
                            .optionalFieldOf("path_patterns", List.of())
                            .forGetter(IgnoreSet::pathPatterns),
                    Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf())
                            .optionalFieldOf("namespace_patterns", Map.of())
                            .forGetter(IgnoreSet::namespacePatterns),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("recipe_types", List.of())
                            .forGetter(IgnoreSet::recipeTypes),
                    Codec.STRING
                            .listOf()
                            .optionalFieldOf("recipe_id_patterns", List.of())
                            .forGetter(IgnoreSet::recipeIdPatterns),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("expected_unreadable_types", List.of())
                            .forGetter(IgnoreSet::expectedUnreadableTypes))
            .apply(instance, IgnoreSet::new));
}
