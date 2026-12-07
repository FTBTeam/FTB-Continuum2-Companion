package dev.ftb.mods.ftbcontinuum2companion.verifier;

import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import dev.shadowsoffire.hostilenetworks.data.BlockDataModel;
import dev.shadowsoffire.hostilenetworks.data.DataModel;
import dev.shadowsoffire.hostilenetworks.data.DataModelRegistry;
import dev.shadowsoffire.hostilenetworks.item.DataModelItem;
import dev.shadowsoffire.hostilenetworks.util.DisplayableBlock;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HostileDataCenter {
    public static final ResourceLocation DATA_CENTER_TYPE = ResourceLocation.parse("continuum2:data_center");
    public static final ResourceLocation ATTUNE_TYPE = ResourceLocation.parse("continuum2:data_model_attune");

    private static final Logger LOGGER = LoggerFactory.getLogger(HostileDataCenter.class);
    private static final Node DATA_MODEL = Node.item(DataModelNodes.ITEM);
    private static final Node BLANK_MODEL = Node.item(ResourceLocation.parse("hostilenetworks:blank_data_model"));
    private static final Node SIM_CHAMBER = Node.item(ResourceLocation.parse("hostilenetworks:sim_chamber"));
    private static final Node DATA_CENTER = Node.item(ResourceLocation.parse("hostilenetworks:data_center"));

    private HostileDataCenter() {}

    public static int addTo(List<GraphRecipe> parsed, MinecraftServer server) {
        int fabricated = fabricatedModels(parsed, server);
        int attuned = 0;
        int centers = 0;
        for (ResourceLocation key : DataModelRegistry.INSTANCE.getKeys()) {
            DataModel model = DataModelRegistry.INSTANCE.getValue(key);
            if (model == null) {
                continue;
            }
            Node node = DataModelNodes.of(key);
            if (model instanceof BlockDataModel block && addAttunement(parsed, key, block, node)) {
                attuned++;
            }
            if (addDataCenter(parsed, key, model, node)) {
                centers++;
            }
        }
        LOGGER.info(
                "[verifier] Hostile Networks: {} Data Center recipes read as continuum2:verifier/data_model/<model>"
                        + " nodes, {} block model attunements and {} fabricated models; kill and spawner attunement"
                        + " are not modelled",
                centers,
                attuned,
                fabricated);
        return centers + attuned + fabricated;
    }

    private static int fabricatedModels(List<GraphRecipe> parsed, MinecraftServer server) {
        List<GraphRecipe> added = new ArrayList<>();
        for (GraphRecipe recipe : parsed) {
            if (!recipe.outputs().contains(DATA_MODEL)) {
                continue;
            }
            RecipeHolder<?> holder =
                    server.getRecipeManager().byKey(recipe.id()).orElse(null);
            if (holder == null) {
                continue;
            }
            Set<Node> models = storedModels(holder.value());
            if (!models.isEmpty()) {
                added.add(new GraphRecipe(recipe.id(), recipe.type(), recipe.inputs(), Set.copyOf(models)));
            }
        }
        parsed.addAll(added);
        return added.size();
    }

    private static Set<Node> storedModels(Recipe<?> recipe) {
        Set<Node> models = new LinkedHashSet<>();
        if (!(recipe instanceof MachineRecipe machine) || machine.itemOutputs == null) {
            return models;
        }
        for (MachineRecipe.ItemOutput output : machine.itemOutputs) {
            ItemStack stack = output.getStack();
            if (!(stack.getItem() instanceof DataModelItem)) {
                continue;
            }
            DynamicHolder<DataModel> stored = DataModelItem.getStoredModel(stack);
            if (stored.isBound()) {
                ResourceLocation key = DataModelRegistry.INSTANCE.getKey(stored.get());
                if (key != null) {
                    models.add(DataModelNodes.of(key));
                }
            }
        }
        return models;
    }

    private static boolean addAttunement(
            List<GraphRecipe> parsed, ResourceLocation key, BlockDataModel model, Node node) {
        Set<Node> blocks = new LinkedHashSet<>();
        addBlock(blocks, model.block());
        for (DisplayableBlock variant : model.variants()) {
            addBlock(blocks, variant);
        }
        if (blocks.isEmpty()) {
            return false;
        }
        parsed.add(new GraphRecipe(
                id("attune", key), ATTUNE_TYPE, List.of(Set.of(BLANK_MODEL), Set.copyOf(blocks)), Set.of(node)));
        return true;
    }

    private static void addBlock(Set<Node> blocks, @Nullable DisplayableBlock display) {
        if (display == null) {
            return;
        }
        Block block = display.block();
        if (block != null && block.asItem() != Items.AIR) {
            blocks.add(Node.of(block.asItem()));
        }
    }

    private static boolean addDataCenter(List<GraphRecipe> parsed, ResourceLocation key, DataModel model, Node node) {
        Set<Node> drops = new LinkedHashSet<>();
        for (ItemStack stack : model.fabDrops()) {
            if (!stack.isEmpty()) {
                drops.add(Node.of(stack));
            }
        }
        if (drops.isEmpty()) {
            return false;
        }
        List<Set<Node>> inputs = new ArrayList<>();
        inputs.add(Set.of(node));
        inputs.add(Set.of(SIM_CHAMBER));
        inputs.add(Set.of(DATA_CENTER));
        Set<Node> fuel = new LinkedHashSet<>();
        for (ItemStack stack : model.input().getItems()) {
            if (!stack.isEmpty()) {
                fuel.add(Node.of(stack));
            }
        }
        if (!fuel.isEmpty()) {
            inputs.add(Set.copyOf(fuel));
        }
        parsed.add(new GraphRecipe(id("data_center", key), DATA_CENTER_TYPE, List.copyOf(inputs), Set.copyOf(drops)));
        return true;
    }

    private static ResourceLocation id(String kind, ResourceLocation key) {
        return ResourceLocation.fromNamespaceAndPath(
                "continuum2", "verifier/" + kind + "/" + key.getNamespace() + "/" + key.getPath());
    }
}
