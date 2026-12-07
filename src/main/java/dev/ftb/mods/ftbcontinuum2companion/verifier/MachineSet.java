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
        Map<String, Either<List<ResourceLocation>, ConditionRule>> conditions,
        Map<String, Either<List<List<ResourceLocation>>, StageGrant>> stages,
        Map<String, List<ResourceLocation>> patterns) {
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
                    Codec.unboundedMap(Codec.STRING, Codec.either(ResourceLocation.CODEC.listOf(), ConditionRule.CODEC))
                            .optionalFieldOf("conditions", Map.of())
                            .forGetter(MachineSet::conditions),
                    Codec.unboundedMap(
                                    Codec.STRING,
                                    Codec.either(ResourceLocation.CODEC.listOf().listOf(), StageGrant.CODEC))
                            .optionalFieldOf("stages", Map.of())
                            .forGetter(MachineSet::stages),
                    Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC.listOf())
                            .optionalFieldOf("patterns", Map.of())
                            .forGetter(MachineSet::patterns))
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

        public Option withoutEnergy() {
            List<ResourceLocation> unpowered = with.stream()
                    .filter(id -> !id.getNamespace().equals("continuum2")
                            || !id.getPath().startsWith("verifier/power/"))
                    .toList();
            return new Option(machine, unpowered, Optional.empty(), false, false);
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

    public record StageGrant(Optional<ResourceLocation> dimension, List<List<ResourceLocation>> requires) {
        public static StageGrant ofItems(List<List<ResourceLocation>> requires) {
            return new StageGrant(Optional.empty(), requires);
        }

        public static final Codec<StageGrant> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        ResourceLocation.CODEC.optionalFieldOf("dimension").forGetter(StageGrant::dimension),
                        ResourceLocation.CODEC
                                .listOf()
                                .listOf()
                                .optionalFieldOf("requires", List.of())
                                .forGetter(StageGrant::requires))
                .apply(instance, StageGrant::new));
    }

    public record ConditionRule(
            String kind,
            Optional<ResourceLocation> hatchType,
            Optional<ResourceLocation> outputHatchType,
            List<ResourceLocation> hatches,
            List<ResourceLocation> outputHatches,
            List<List<ResourceLocation>> requires,
            List<List<ResourceLocation>> outputRequires,
            boolean kineticTiers) {
        public static final String HATCH = "hatch";
        public static final String UPGRADE_SLOT = "upgrade_slot";
        public static final String FREE = "free";
        public static final String NO_ENERGY = "no_energy";
        public static final String STAGE = "stage";

        public static ConditionRule ofHatches(List<ResourceLocation> hatches) {
            return new ConditionRule(
                    HATCH, Optional.empty(), Optional.empty(), hatches, List.of(), List.of(), List.of(), false);
        }

        public static final Codec<ConditionRule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        Codec.STRING.optionalFieldOf("kind", HATCH).forGetter(ConditionRule::kind),
                        ResourceLocation.CODEC.optionalFieldOf("hatch_type").forGetter(ConditionRule::hatchType),
                        ResourceLocation.CODEC
                                .optionalFieldOf("output_hatch_type")
                                .forGetter(ConditionRule::outputHatchType),
                        ResourceLocation.CODEC
                                .listOf()
                                .optionalFieldOf("hatches", List.of())
                                .forGetter(ConditionRule::hatches),
                        ResourceLocation.CODEC
                                .listOf()
                                .optionalFieldOf("output_hatches", List.of())
                                .forGetter(ConditionRule::outputHatches),
                        ResourceLocation.CODEC
                                .listOf()
                                .listOf()
                                .optionalFieldOf("requires", List.of())
                                .forGetter(ConditionRule::requires),
                        ResourceLocation.CODEC
                                .listOf()
                                .listOf()
                                .optionalFieldOf("output_requires", List.of())
                                .forGetter(ConditionRule::outputRequires),
                        Codec.BOOL.optionalFieldOf("kinetic_tiers", false).forGetter(ConditionRule::kineticTiers))
                .apply(instance, ConditionRule::new));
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
