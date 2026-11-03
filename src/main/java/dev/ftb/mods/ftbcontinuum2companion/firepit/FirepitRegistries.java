package dev.ftb.mods.ftbcontinuum2companion.firepit;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FirepitRegistries {
    private static final String NAMESPACE = "continuum2";
    public static final TagKey<Block> FIREPIT_FLOOR =
            BlockTags.create(ResourceLocation.fromNamespaceAndPath(NAMESPACE, "firepit_floor"));
    public static final TagKey<Block> FIREPIT_HULL =
            BlockTags.create(ResourceLocation.fromNamespaceAndPath(NAMESPACE, "firepit_hull"));
    public static final TagKey<Item> FIREPIT_IGNITORS =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath(NAMESPACE, "firepit_ignitors"));
    public static final TagKey<Item> FIREPIT_PREVIEW_TOOLS =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath(NAMESPACE, "firepit_preview_tools"));
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NAMESPACE);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NAMESPACE);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NAMESPACE);
    public static final DeferredRegister<net.minecraft.world.item.crafting.RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, NAMESPACE);
    public static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, NAMESPACE);

    public static final DeferredBlock<FirepitBlock> FIREPIT = BLOCKS.register(
            "firepit",
            () -> new FirepitBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .strength(2.5F)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(FirepitBlock.LIT) ? 13 : 0)));
    public static final DeferredItem<BlockItem> FIREPIT_ITEM =
            ITEMS.register("firepit", () -> new BlockItem(FIREPIT.get(), new Item.Properties()));
    public static final net.neoforged.neoforge.registries.DeferredHolder<
                    BlockEntityType<?>, BlockEntityType<FirepitBlockEntity>>
            FIREPIT_BE = BLOCK_ENTITIES.register(
                    "firepit",
                    () -> BlockEntityType.Builder.of(FirepitBlockEntity::new, FIREPIT.get())
                            .build(null));
    public static final net.neoforged.neoforge.registries.DeferredHolder<
                    net.minecraft.world.item.crafting.RecipeType<?>,
                    net.minecraft.world.item.crafting.RecipeType<FirepitRecipe>>
            FIREPIT_RECIPE_TYPE = RECIPE_TYPES.register("firepit", () -> FirepitRecipe.TYPE);
    public static final net.neoforged.neoforge.registries.DeferredHolder<
                    net.minecraft.world.item.crafting.RecipeSerializer<?>, FirepitRecipe.Serializer>
            FIREPIT_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register("firepit", FirepitRecipe.Serializer::new);

    private FirepitRegistries() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        RECIPE_TYPES.register(bus);
        RECIPE_SERIALIZERS.register(bus);
        bus.addListener(FirepitRegistries::buildCreativeTabs);
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(FIREPIT_ITEM.get());
        }
    }
}
