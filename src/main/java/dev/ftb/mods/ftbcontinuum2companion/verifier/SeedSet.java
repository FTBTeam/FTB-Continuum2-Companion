package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

public record SeedSet(
        String era,
        List<ResourceLocation> items,
        List<ResourceLocation> itemTags,
        List<ResourceLocation> fluids,
        List<ResourceLocation> fluidTags,
        List<ResourceLocation> chemicals,
        List<ResourceLocation> hostileItems,
        List<ResourceLocation> hostileItemTags,
        List<ResourceLocation> excludedItems,
        List<Gated> gated) {
    public record Gated(
            String name,
            List<ResourceLocation> requires,
            List<ResourceLocation> items,
            List<ResourceLocation> itemTags,
            List<ResourceLocation> fluids) {
        public static final Codec<Gated> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        Codec.STRING.fieldOf("name").forGetter(Gated::name),
                        ResourceLocation.CODEC.listOf().fieldOf("requires").forGetter(Gated::requires),
                        ResourceLocation.CODEC
                                .listOf()
                                .optionalFieldOf("items", List.of())
                                .forGetter(Gated::items),
                        ResourceLocation.CODEC
                                .listOf()
                                .optionalFieldOf("item_tags", List.of())
                                .forGetter(Gated::itemTags),
                        ResourceLocation.CODEC
                                .listOf()
                                .optionalFieldOf("fluids", List.of())
                                .forGetter(Gated::fluids))
                .apply(instance, Gated::new));
    }

    public static final Codec<SeedSet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.fieldOf("era").forGetter(SeedSet::era),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("items", List.of())
                            .forGetter(SeedSet::items),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("item_tags", List.of())
                            .forGetter(SeedSet::itemTags),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("fluids", List.of())
                            .forGetter(SeedSet::fluids),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("fluid_tags", List.of())
                            .forGetter(SeedSet::fluidTags),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("chemicals", List.of())
                            .forGetter(SeedSet::chemicals),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("hostile_items", List.of())
                            .forGetter(SeedSet::hostileItems),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("hostile_item_tags", List.of())
                            .forGetter(SeedSet::hostileItemTags),
                    ResourceLocation.CODEC
                            .listOf()
                            .optionalFieldOf("excluded_items", List.of())
                            .forGetter(SeedSet::excludedItems),
                    Gated.CODEC.listOf().optionalFieldOf("gated", List.of()).forGetter(SeedSet::gated))
            .apply(instance, SeedSet::new));

    public int size() {
        return items.size() + itemTags.size() + fluids.size() + fluidTags.size() + chemicals.size();
    }

    public int hostileSize() {
        return hostileItems.size() + hostileItemTags.size();
    }

    public SeedSet mergedWith(SeedSet other) {
        return new SeedSet(
                era,
                union(items, other.items),
                union(itemTags, other.itemTags),
                union(fluids, other.fluids),
                union(fluidTags, other.fluidTags),
                union(chemicals, other.chemicals),
                union(hostileItems, other.hostileItems),
                union(hostileItemTags, other.hostileItemTags),
                union(excludedItems, other.excludedItems),
                java.util.stream.Stream.concat(gated.stream(), other.gated.stream())
                        .toList());
    }

    private static List<ResourceLocation> union(List<ResourceLocation> first, List<ResourceLocation> second) {
        Set<ResourceLocation> out = new LinkedHashSet<>(first);
        out.addAll(second);
        return List.copyOf(out);
    }
}
