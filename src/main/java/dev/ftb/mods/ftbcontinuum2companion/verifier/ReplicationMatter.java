package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.buuz135.replication.calculation.MatterValue;
import com.buuz135.replication.recipe.MatterValueRecipe;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

final class ReplicationMatter {
    static final ResourceLocation DISINTEGRATION_TYPE = ResourceLocation.parse("continuum2:disintegration");
    static final ResourceLocation PRINT_TYPE = ResourceLocation.parse("continuum2:replication_print");

    private static final ResourceLocation DISINTEGRATOR = ResourceLocation.parse("replication:disintegrator");
    private static final ResourceLocation REPLICATOR = ResourceLocation.parse("replication:replicator");
    private static final TagKey<Item> PARADOX_SOURCES =
            TagKey.create(Registries.ITEM, ResourceLocation.parse("continuum2:paradox_matter_sources"));
    private static final String PARADOX = "paradox";

    private final Map<Item, Map<String, Double>> values = new LinkedHashMap<>();

    boolean collect(Recipe<?> recipe) {
        if (!(recipe instanceof MatterValueRecipe value)) {
            return false;
        }
        Map<String, Double> matter = new LinkedHashMap<>();
        if (value.matter != null) {
            for (MatterValue entry : value.matter) {
                if (entry.getMatter() != null && entry.getAmount() > 0) {
                    matter.merge(MatterNodes.name(entry.getMatter().getName()), entry.getAmount(), Double::sum);
                }
            }
        }
        if (value.input != null && !matter.isEmpty()) {
            for (ItemStack stack : value.input.getItems()) {
                if (!stack.isEmpty()) {
                    values.put(stack.getItem(), Map.copyOf(matter));
                }
            }
        }
        return true;
    }

    int valued() {
        return values.size();
    }

    List<GraphRecipe> recipes(Map<Node, Set<Node>> patterns, List<String> unprintable) {
        List<GraphRecipe> out = new ArrayList<>();
        Item disintegrator = BuiltInRegistries.ITEM.getOptional(DISINTEGRATOR).orElse(null);
        Item replicator = BuiltInRegistries.ITEM.getOptional(REPLICATOR).orElse(null);
        if (disintegrator != null) {
            Node machine = Node.of(disintegrator);
            for (Map.Entry<Item, Map<String, Double>> entry : values.entrySet()) {
                boolean paradoxSource = new ItemStack(entry.getKey()).is(PARADOX_SOURCES);
                Set<Node> matter = new LinkedHashSet<>();
                for (String type : entry.getValue().keySet()) {
                    if (paradoxSource || !PARADOX.equals(type)) {
                        matter.add(MatterNodes.of(type));
                    }
                }
                if (matter.isEmpty()) {
                    continue;
                }
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(entry.getKey());
                out.add(new GraphRecipe(
                        DISINTEGRATION_TYPE.withSuffix("/" + id.getNamespace() + "/" + id.getPath()),
                        DISINTEGRATION_TYPE,
                        List.of(Set.of(Node.of(entry.getKey())), Set.of(machine)),
                        Set.copyOf(matter)));
            }
        }
        if (replicator != null) {
            Node machine = Node.of(replicator);
            for (Map.Entry<Node, Set<Node>> carrier : patterns.entrySet()) {
                for (Node target : carrier.getValue()) {
                    Item item = BuiltInRegistries.ITEM.getOptional(target.id()).orElse(null);
                    Map<String, Double> matter = item == null ? null : values.get(item);
                    if (matter == null || matter.isEmpty()) {
                        unprintable.add(target + " (pattern on " + carrier.getKey() + ")");
                        continue;
                    }
                    List<Set<Node>> inputs = new ArrayList<>();
                    inputs.add(Set.of(carrier.getKey()));
                    inputs.add(Set.of(machine));
                    for (String type : matter.keySet()) {
                        inputs.add(Set.of(MatterNodes.of(type)));
                    }
                    out.add(new GraphRecipe(
                            PRINT_TYPE.withSuffix("/" + carrier.getKey().id().getPath() + "/"
                                    + target.id().getNamespace() + "/"
                                    + target.id().getPath()),
                            PRINT_TYPE,
                            List.copyOf(inputs),
                            Set.of(target)));
                }
            }
        }
        return out;
    }
}
