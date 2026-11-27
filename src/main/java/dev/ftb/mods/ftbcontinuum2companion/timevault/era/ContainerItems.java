package dev.ftb.mods.ftbcontinuum2companion.timevault.era;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ContainerItems {
    private static final Logger LOGGER = LoggerFactory.getLogger(ContainerItems.class);

    private static final Set<String> ITEM_LIST_KEYS = Set.of(
            "Items", "items", "Inventory", "inventory", "inv", "Contents", "contents", "ContainerItems", "handler");

    private static final int MAX_DEPTH = 4;

    private static final Set<String> FOREIGN_ITEM_COMPONENTS = Set.of("mekanism:items");

    private static final Set<String> REMOTE_STORAGE_COMPONENTS = Set.of(
            "sophisticatedcore:storage_uuid",
            "sophisticatedcore:linked_storage_endpoint",
            "sophisticatedcore:linked_storage_primary_endpoint",
            "sophisticatedcore:ender_linker_target");

    private static final Set<String> CAPTURED_BLOCK_COMPONENTS = Set.of("mekanism:block_data");

    private static final Set<String> AMOUNT_STORAGE_COMPONENTS =
            Set.of("modern_industrialization:item_storage", "modern_industrialization:fluid_storage");

    private static final Map<String, String> INVENTORY_COMPONENTS = Map.of(
            "ae2:crafting_inv", "",
            "mcjtylib:item_inventory", "items",
            "pneumaticcraft:saved_inv", "",
            "pneumaticcraft:smartchest_saved_inv", "inventory",
            "sophisticatedcore:lenient_container", "",
            "sophisticatedcore:cooking_inventory", "",
            "sophisticatedcore:input_item", "",
            "sophisticatedcore:result_item", "");

    private static final Set<String> FLUID_COMPONENTS =
            Set.of("sophisticatedcore:fluid_contents", "framedblocks:tank_contents");

    private static final String FRAMED_CAMO_COMPONENT = "framedblocks:camo_list";

    private static final String FRAMED_EMPTY_CAMO = "framedblocks:empty";

    private static final String FRAMED_FLOWER_COMPONENT = "framedblocks:potted_flower";

    private static final String AIR = "minecraft:air";

    private static final ResourceLocation FLUID_EMPTY = ResourceLocation.withDefaultNamespace("empty");

    private static final Set<DataComponentType<?>> VANILLA_ENTITY_CARRIERS =
            Set.of(DataComponents.ENTITY_DATA, DataComponents.CUSTOM_DATA);

    private static final Map<Item, Boolean> TYPE_CACHE = new ConcurrentHashMap<>();

    private static final List<Predicate<Item>> TYPE_DETECTORS = new CopyOnWriteArrayList<>();

    private ContainerItems() {}

    public static boolean holdsItems(ItemStack stack) {
        if (stack.isEmpty() || !CompanionConfig.blockContainerItems()) {
            return false;
        }
        if (carriesContents(stack)) {
            return true;
        }
        return !ItemEraResolver.isAllowedContainer(stack) && isContainerType(stack.getItem());
    }

    public static void addTypeDetector(Predicate<Item> detector) {
        TYPE_DETECTORS.add(detector);
        TYPE_CACHE.clear();
    }

    public static boolean isContainerType(Item item) {
        return TYPE_CACHE.computeIfAbsent(item, ContainerItems::probeType);
    }

    private static boolean probeType(Item item) {
        if (item instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock) {
            return true;
        }
        ItemStack probe = new ItemStack(item);
        try {
            if (probe.getCapability(Capabilities.ItemHandler.ITEM) != null) {
                return true;
            }
            for (Predicate<Item> detector : TYPE_DETECTORS) {
                if (detector.test(item)) {
                    return true;
                }
            }
        } catch (RuntimeException e) {
            LOGGER.warn(
                    "[time vault] {} threw while being probed for an inventory; treating it as a container",
                    BuiltInRegistries.ITEM.getKey(item),
                    e);
            return true;
        }
        return false;
    }

    private static boolean carriesContents(ItemStack stack) {
        return contentsReason(stack) != null;
    }

    @Nullable
    private static String contentsReason(ItemStack stack) {
        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container != null && container.nonEmptyStream().findAny().isPresent()) {
            return "container_component";
        }
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null && !bundle.isEmpty()) {
            return "bundle_contents";
        }
        if (hasNestedItems(stack.get(DataComponents.BLOCK_ENTITY_DATA))) {
            return "block_entity_data";
        }
        if (hasNestedItems(stack.get(DataComponents.CUSTOM_DATA))) {
            return "custom_data";
        }
        String foreign = foreignComponentReason(stack);
        if (foreign != null) {
            return foreign;
        }
        String fluid = fluidReason(stack);
        if (fluid != null) {
            return fluid;
        }
        return entityReason(stack);
    }

    @Nullable
    private static String fluidReason(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof BucketItem || item instanceof MilkBucketItem) {
            return null;
        }
        try {
            IFluidHandlerItem handler = stack.getCapability(Capabilities.FluidHandler.ITEM);
            if (handler != null) {
                for (int tank = 0; tank < handler.getTanks(); tank++) {
                    if (!handler.getFluidInTank(tank).isEmpty()) {
                        return "fluid_handler";
                    }
                }
            }
        } catch (RuntimeException e) {
            LOGGER.warn(
                    "[time vault] {} threw while its fluid contents were read; treating it as a container",
                    BuiltInRegistries.ITEM.getKey(item),
                    e);
            return "fluid_handler";
        }
        if (hasNestedFluid(stack.get(DataComponents.BLOCK_ENTITY_DATA))
                || hasNestedFluid(stack.get(DataComponents.CUSTOM_DATA))) {
            return "fluid_data";
        }
        return fluidComponentReason(stack);
    }

    @Nullable
    private static String fluidComponentReason(ItemStack stack) {
        DataComponentPatch patch = stack.getComponentsPatch();
        if (patch.isEmpty()) {
            return null;
        }
        for (Map.Entry<DataComponentType<?>, Optional<?>> entry : patch.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            Object value = entry.getValue().get();
            DataComponentType<?> type = entry.getKey();
            ResourceLocation id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
            String name = id == null ? "unknown" : id.toString();
            if (value instanceof SimpleFluidContent content) {
                if (!content.isEmpty()) {
                    return "fluid_component:" + name;
                }
                continue;
            }
            if (value instanceof FluidStack fluid) {
                if (!fluid.isEmpty()) {
                    return "fluid_component:" + name;
                }
                continue;
            }
            if (id == null || ResourceLocation.DEFAULT_NAMESPACE.equals(id.getNamespace())) {
                continue;
            }
            if (holdsFluid(encode(type, value), 0)) {
                return "fluid_component:" + name;
            }
        }
        return null;
    }

    private static boolean hasNestedFluid(CustomData data) {
        return data != null && holdsFluid(data.getUnsafe(), 0);
    }

    private static boolean holdsFluid(Tag tag, int depth) {
        if (depth > MAX_DEPTH) {
            return false;
        }
        if (tag instanceof CompoundTag compound) {
            if (looksLikeFluid(compound)) {
                return true;
            }
            for (String key : compound.getAllKeys()) {
                if (holdsFluid(compound.get(key), depth + 1)) {
                    return true;
                }
            }
        } else if (tag instanceof ListTag list) {
            for (Tag element : list) {
                if (holdsFluid(element, depth + 1)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean looksLikeFluid(CompoundTag tag) {
        boolean current = tag.contains("id", Tag.TAG_STRING)
                && tag.contains("amount", Tag.TAG_ANY_NUMERIC)
                && !tag.contains("count", Tag.TAG_ANY_NUMERIC)
                && tag.getLong("amount") > 0
                && isFluidId(tag.getString("id"));
        boolean legacy = tag.contains("FluidName", Tag.TAG_STRING)
                && tag.contains("Amount", Tag.TAG_ANY_NUMERIC)
                && tag.getLong("Amount") > 0;
        return current || legacy;
    }

    private static boolean isFluidId(String raw) {
        ResourceLocation id = ResourceLocation.tryParse(raw);
        return id != null && BuiltInRegistries.FLUID.containsKey(id) && !FLUID_EMPTY.equals(id);
    }

    @Nullable
    private static String entityReason(ItemStack stack) {
        DataComponentPatch patch = stack.getComponentsPatch();
        if (patch.isEmpty()) {
            return null;
        }
        for (Map.Entry<DataComponentType<?>, Optional<?>> entry : patch.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            DataComponentType<?> type = entry.getKey();
            ResourceLocation id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
            if (id == null
                    || (ResourceLocation.DEFAULT_NAMESPACE.equals(id.getNamespace())
                            && !VANILLA_ENTITY_CARRIERS.contains(type))) {
                continue;
            }
            if (encode(type, entry.getValue().get()) instanceof CompoundTag compound && carriesEntity(compound, 0)) {
                return "entity:" + id;
            }
        }
        return null;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static <T> Tag encode(DataComponentType<T> type, Object value) {
        Codec<T> codec = type.codec();
        if (codec == null) {
            return null;
        }
        try {
            return codec.encodeStart(ops(), (T) value).result().orElse(null);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static DynamicOps<Tag> ops() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? NbtOps.INSTANCE : server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
    }

    private static boolean carriesEntity(CompoundTag tag, int depth) {
        if (looksLikeEntity(tag)) {
            return true;
        }
        if (depth >= MAX_DEPTH) {
            return false;
        }
        for (String key : tag.getAllKeys()) {
            Tag value = tag.get(key);
            if (value instanceof CompoundTag compound && carriesEntity(compound, depth + 1)) {
                return true;
            }
            if (value instanceof ListTag list) {
                for (Tag element : list) {
                    if (element instanceof CompoundTag compound && carriesEntity(compound, depth + 1)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean looksLikeEntity(CompoundTag tag) {
        boolean living = tag.contains("Health", Tag.TAG_ANY_NUMERIC)
                && (tag.contains("attributes", Tag.TAG_LIST)
                        || tag.contains("Attributes", Tag.TAG_LIST)
                        || tag.contains("Brain", Tag.TAG_COMPOUND));
        boolean placed = tag.contains("Pos", Tag.TAG_LIST)
                && (tag.contains("Motion", Tag.TAG_LIST) || tag.contains("Rotation", Tag.TAG_LIST));
        return living || placed;
    }

    @Nullable
    private static String foreignComponentReason(ItemStack stack) {
        DataComponentPatch patch = stack.getComponentsPatch();
        if (patch.isEmpty()) {
            return null;
        }
        for (Map.Entry<DataComponentType<?>, Optional<?>> entry : patch.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(entry.getKey());
            if (id == null) {
                continue;
            }
            String key = id.toString();
            if (REMOTE_STORAGE_COMPONENTS.contains(key) || CAPTURED_BLOCK_COMPONENTS.contains(key)) {
                return "component:" + key;
            }
            if (AMOUNT_STORAGE_COMPONENTS.contains(key)) {
                Tag stored = encode(entry.getKey(), entry.getValue().get());
                if (!(stored instanceof CompoundTag compound) || compound.getLong("amount") > 0) {
                    return "component:" + key;
                }
                continue;
            }
            boolean foreign = FOREIGN_ITEM_COMPONENTS.contains(key);
            String field = INVENTORY_COMPONENTS.get(key);
            boolean fluid = FLUID_COMPONENTS.contains(key);
            boolean camo = FRAMED_CAMO_COMPONENT.equals(key);
            boolean flower = FRAMED_FLOWER_COMPONENT.equals(key);
            if (!foreign && field == null && !fluid && !camo && !flower) {
                continue;
            }
            Tag part = encode(entry.getKey(), entry.getValue().get());
            if (part == null) {
                return "component:" + key;
            }
            if (foreign
                    && ((part instanceof ListTag list && !list.isEmpty())
                            || (part instanceof CompoundTag compound && scan(compound, 0)))) {
                return "component:" + key;
            }
            if (field != null) {
                Tag slots = field.isEmpty() ? part : part instanceof CompoundTag compound ? compound.get(field) : null;
                if (slots != null && holdsStack(slots, 0)) {
                    return "component:" + key;
                }
            }
            if (fluid && holdsFluid(part, 0)) {
                return "component:" + key;
            }
            if (camo && holdsCamo(part)) {
                return "component:" + key;
            }
            if (flower && part instanceof StringTag name && !AIR.equals(name.getAsString())) {
                return "component:" + key;
            }
        }
        return null;
    }

    private static boolean holdsCamo(Tag tag) {
        if (!(tag instanceof ListTag list)) {
            return false;
        }
        for (Tag element : list) {
            if (element instanceof CompoundTag camo
                    && !camo.isEmpty()
                    && !FRAMED_EMPTY_CAMO.equals(camo.getString("type"))) {
                return true;
            }
        }
        return false;
    }

    private static boolean holdsStack(Tag tag, int depth) {
        if (depth > MAX_DEPTH) {
            return false;
        }
        if (tag instanceof CompoundTag compound) {
            if (looksLikeItem(compound)) {
                return true;
            }
            for (String key : compound.getAllKeys()) {
                if (holdsStack(compound.get(key), depth + 1)) {
                    return true;
                }
            }
        } else if (tag instanceof ListTag list) {
            for (Tag element : list) {
                if (holdsStack(element, depth + 1)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static String reason(ItemStack stack) {
        if (stack.isEmpty() || !CompanionConfig.blockContainerItems()) {
            return "";
        }
        String contents = contentsReason(stack);
        if (contents != null) {
            return contents;
        }
        if (!isContainerType(stack.getItem())) {
            return "";
        }
        return ItemEraResolver.isAllowedContainer(stack) ? "allowed" : "type_probe";
    }

    private static boolean hasNestedItems(CustomData data) {
        return data != null && scan(data.getUnsafe(), 0);
    }

    private static boolean scan(CompoundTag tag, int depth) {
        if (depth > MAX_DEPTH) {
            return false;
        }
        for (String key : tag.getAllKeys()) {
            Tag value = tag.get(key);
            if (value instanceof ListTag list) {
                if (ITEM_LIST_KEYS.contains(key) && !list.isEmpty()) {
                    return true;
                }
                for (Tag element : list) {
                    if (element instanceof CompoundTag compound
                            && (looksLikeItem(compound) || scan(compound, depth + 1))) {
                        return true;
                    }
                }
            } else if (value instanceof CompoundTag compound
                    && (looksLikeItem(compound) || scan(compound, depth + 1))) {
                return true;
            }
        }
        return false;
    }

    private static boolean looksLikeItem(CompoundTag tag) {
        return tag.contains("id", Tag.TAG_STRING)
                && (tag.contains("count", Tag.TAG_ANY_NUMERIC) || tag.contains("Count", Tag.TAG_ANY_NUMERIC));
    }
}
