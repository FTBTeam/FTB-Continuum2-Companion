package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

public record MachineSet(
        String reason,
        Map<String, List<Either<ResourceLocation, Option>>> machines,
        Optional<EuModel> eu,
        Optional<String> power,
        List<String> unpowered,
        Map<String, List<Either<ResourceLocation, Option>>> generators,
        Map<String, List<ResourceLocation>> conditions) {
    public static final Codec<MachineSet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.optionalFieldOf("reason", "").forGetter(MachineSet::reason),
                    Codec.unboundedMap(
                                    Codec.STRING,
                                    Codec.either(ResourceLocation.CODEC, Option.CODEC)
                                            .listOf())
                            .optionalFieldOf("machines", Map.of())
                            .forGetter(MachineSet::machines),
                    EuModel.CODEC.optionalFieldOf("eu").forGetter(MachineSet::eu),
                    Codec.STRING.optionalFieldOf("power").forGetter(MachineSet::power),
                    Codec.STRING
                            .listOf()
                            .optionalFieldOf("unpowered", List.of())
                            .forGetter(MachineSet::unpowered),
                    Codec.unboundedMap(
                                    Codec.STRING,
                                    Codec.either(ResourceLocation.CODEC, Option.CODEC)
                                            .listOf())
                            .optionalFieldOf("generators", Map.of())
                            .forGetter(MachineSet::generators),
                    Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC.listOf())
                            .optionalFieldOf("conditions", Map.of())
                            .forGetter(MachineSet::conditions))
            .apply(instance, MachineSet::new));

    public static ResourceLocation powerNode(String kind) {
        return ResourceLocation.fromNamespaceAndPath("continuum2", "verifier/power/" + kind);
    }

    public record Band(String name, long maxEu) {
        public static final Codec<Band> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        Codec.STRING.fieldOf("name").forGetter(Band::name),
                        Codec.LONG.fieldOf("max_eu").forGetter(Band::maxEu))
                .apply(instance, Band::new));
    }

    public record Capacity(ResourceLocation id, long maxEu) {
        public static final Codec<Capacity> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        ResourceLocation.CODEC.fieldOf("id").forGetter(Capacity::id),
                        Codec.LONG.fieldOf("max_eu").forGetter(Capacity::maxEu))
                .apply(instance, Capacity::new));
    }

    public record Option(
            ResourceLocation machine,
            List<ResourceLocation> with,
            Optional<Long> maxEu,
            boolean hulls,
            boolean hatches) {
        public static Option of(ResourceLocation machine) {
            return new Option(machine, List.of(), Optional.empty(), false, false);
        }

        public Option plus(ResourceLocation extra) {
            List<ResourceLocation> extended = new ArrayList<>(with);
            extended.add(extra);
            return new Option(machine, List.copyOf(extended), maxEu, hulls, hatches);
        }

        public static final Codec<Option> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        ResourceLocation.CODEC.fieldOf("machine").forGetter(Option::machine),
                        ResourceLocation.CODEC
                                .listOf()
                                .optionalFieldOf("with", List.of())
                                .forGetter(Option::with),
                        Codec.LONG.optionalFieldOf("max_eu").forGetter(Option::maxEu),
                        Codec.BOOL.optionalFieldOf("hulls", false).forGetter(Option::hulls),
                        Codec.BOOL.optionalFieldOf("hatches", false).forGetter(Option::hatches))
                .apply(instance, Option::new));
    }

    public record EuModel(
            List<Band> tiers, List<Capacity> hulls, List<Capacity> hatches, Map<String, List<Option>> types) {
        public static final Codec<EuModel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        Band.CODEC.listOf().optionalFieldOf("tiers", List.of()).forGetter(EuModel::tiers),
                        Capacity.CODEC
                                .listOf()
                                .optionalFieldOf("hulls", List.of())
                                .forGetter(EuModel::hulls),
                        Capacity.CODEC
                                .listOf()
                                .optionalFieldOf("hatches", List.of())
                                .forGetter(EuModel::hatches),
                        Codec.unboundedMap(Codec.STRING, Option.CODEC.listOf())
                                .optionalFieldOf("types", Map.of())
                                .forGetter(EuModel::types))
                .apply(instance, EuModel::new));
    }
}
