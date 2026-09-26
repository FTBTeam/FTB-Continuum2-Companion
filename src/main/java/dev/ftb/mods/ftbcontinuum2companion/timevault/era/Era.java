package dev.ftb.mods.ftbcontinuum2companion.timevault.era;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

public record Era(
        String id,
        int order,
        String nameKey,
        int color,
        List<ResourceLocation> dimensions,
        List<ResourceLocation> excludedDimensions,
        List<ResourceLocation> dimensionTypes,
        List<DimensionPattern> patterns) {

    public static final int DEFAULT_COLOR = 0x48D6D6;

    public static final Codec<Era> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.fieldOf("id").forGetter(Era::id),
                    Codec.INT.fieldOf("order").forGetter(Era::order),
                    Codec.STRING.optionalFieldOf("name").forGetter(era -> Optional.of(era.nameKey())),
                    Codec.STRING.optionalFieldOf("color").forGetter(era -> Optional.of(era.colorHex())),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("dimensions", List.of())
                            .forGetter(Era::dimensions),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("excluded_dimensions", List.of())
                            .forGetter(Era::excludedDimensions),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("dimension_types", List.of())
                            .forGetter(Era::dimensionTypes),
                    DimensionPattern.CODEC
                            .listOf()
                            .optionalFieldOf("dimension_patterns", List.of())
                            .forGetter(Era::patterns))
            .apply(
                    instance,
                    (id, order, name, color, dims, excluded, types, patterns) -> new Era(
                            id,
                            order,
                            name.orElse("continuum2.era." + id),
                            color.map(Era::parseColor).orElse(DEFAULT_COLOR),
                            dims,
                            excluded,
                            types,
                            patterns)));

    public String colorHex() {
        return String.format("#%06X", color);
    }

    public boolean matchesExactly(ResourceLocation dimension) {
        return dimensions.contains(dimension);
    }

    public boolean isExcluded(ResourceLocation dimension) {
        return excludedDimensions.contains(dimension);
    }

    public boolean matchesPattern(ResourceLocation dimension) {
        return patterns.stream().anyMatch(pattern -> pattern.matches(dimension));
    }

    public boolean matchesType(ResourceLocation dimensionType) {
        return dimensionTypes.contains(dimensionType);
    }

    private static int parseColor(String hex) {
        try {
            return Integer.parseInt(hex.startsWith("#") ? hex.substring(1) : hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return DEFAULT_COLOR;
        }
    }

    public record DimensionPattern(Optional<String> namespace, Optional<String> pathPrefix) {
        public static final Codec<DimensionPattern> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        Codec.STRING.optionalFieldOf("namespace").forGetter(DimensionPattern::namespace),
                        Codec.STRING.optionalFieldOf("path_prefix").forGetter(DimensionPattern::pathPrefix))
                .apply(instance, DimensionPattern::new));

        public boolean matches(ResourceLocation dimension) {
            if (namespace.isEmpty() && pathPrefix.isEmpty()) {
                return false;
            }
            if (namespace.isPresent() && !namespace.get().equals(dimension.getNamespace())) {
                return false;
            }
            return pathPrefix.isEmpty() || dimension.getPath().startsWith(pathPrefix.get());
        }
    }
}
