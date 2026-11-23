package dev.ftb.mods.ftbcontinuum2companion.endgame;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class EndgameContent {
    public static final DeferredBlock<Block> REALITY_CASING = CompanionRegistries.BLOCKS.register(
            "reality_casing",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(6.0F, 12.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.NETHERITE_BLOCK)));

    public static final DeferredBlock<Block> REALITY_GLASS = CompanionRegistries.BLOCKS.register(
            "reality_glass",
            () -> new TransparentBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_MAGENTA)
                    .strength(3.0F, 12.0F)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 4)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .isValidSpawn(Blocks::never)
                    .isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)));

    public static final DeferredBlock<Block> CHRONON_COIL = CompanionRegistries.BLOCKS.register(
            "chronon_coil",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(6.0F, 12.0F)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 7)
                    .sound(SoundType.COPPER)));

    public static final DeferredBlock<Block> PENROSE_CONDUIT = CompanionRegistries.BLOCKS.register(
            "penrose_conduit",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(6.0F, 12.0F)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 11)
                    .sound(SoundType.AMETHYST)));

    public static final DeferredItem<BlockItem> REALITY_CASING_ITEM = blockItem(REALITY_CASING, Rarity.RARE);
    public static final DeferredItem<BlockItem> REALITY_GLASS_ITEM = blockItem(REALITY_GLASS, Rarity.RARE);
    public static final DeferredItem<BlockItem> CHRONON_COIL_ITEM = blockItem(CHRONON_COIL, Rarity.RARE);
    public static final DeferredItem<BlockItem> PENROSE_CONDUIT_ITEM = blockItem(PENROSE_CONDUIT, Rarity.RARE);

    public static final DeferredItem<Item> REALITY_CORE = item("reality_core", Rarity.EPIC, true, 1);
    public static final DeferredItem<Item> PENROSE_HEART = item("penrose_heart", Rarity.EPIC, true, 1);
    public static final DeferredItem<Item> PREHISTORIC_KEYSTONE = item("prehistoric_keystone", Rarity.RARE, false, 1);
    public static final DeferredItem<Item> MODERN_KEYSTONE = item("modern_keystone", Rarity.RARE, false, 1);
    public static final DeferredItem<Item> FUTURE_KEYSTONE = item("future_keystone", Rarity.RARE, false, 1);
    public static final DeferredItem<Item> FLORA_SAMPLE = item("flora_sample", Rarity.UNCOMMON, false, 16);
    public static final DeferredItem<Item> SEED_SAMPLE = item("seed_sample", Rarity.UNCOMMON, false, 16);
    public static final DeferredItem<Item> FAUNA_SAMPLE = item("fauna_sample", Rarity.UNCOMMON, false, 16);
    public static final DeferredItem<Item> ANCIENT_FAUNA_SAMPLE =
            item("ancient_fauna_sample", Rarity.UNCOMMON, false, 16);
    public static final DeferredItem<Item> GENESIS_ARCHIVE = item("genesis_archive", Rarity.EPIC, true, 1);
    public static final DeferredItem<Item> CONSCIOUSNESS_ARCHIVE = item("consciousness_archive", Rarity.EPIC, true, 1);

    public static final DeferredItem<Item> PARADOX_RESONATOR = CompanionRegistries.ITEMS.register(
            "paradox_resonator",
            () -> new ParadoxResonatorItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .fireResistant()
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));

    private EndgameContent() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(EndgameContent::buildCreativeTabs);
        EdgeOfTime.init();
    }

    static void describe(Item item, List<Component> tooltip) {
        tooltip.add(Component.translatable(item.getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }

    private static DeferredItem<BlockItem> blockItem(DeferredBlock<Block> block, Rarity rarity) {
        return CompanionRegistries.ITEMS.register(
                block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties().rarity(rarity)) {
                    @Override
                    public void appendHoverText(
                            ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                        describe(this, tooltip);
                    }
                });
    }

    private static DeferredItem<Item> item(String id, Rarity rarity, boolean glint, int stackSize) {
        Supplier<Item> factory = () -> {
            Item.Properties properties =
                    new Item.Properties().rarity(rarity).stacksTo(stackSize).fireResistant();
            if (glint) {
                properties.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            }
            return new Item(properties) {
                @Override
                public void appendHoverText(
                        ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                    describe(this, tooltip);
                }
            };
        };
        return CompanionRegistries.ITEMS.register(id, factory);
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(REALITY_CASING_ITEM.get());
            event.accept(REALITY_GLASS_ITEM.get());
            event.accept(CHRONON_COIL_ITEM.get());
            event.accept(PENROSE_CONDUIT_ITEM.get());
            event.accept(PARADOX_RESONATOR.get());
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(REALITY_CORE.get());
            event.accept(PENROSE_HEART.get());
            event.accept(PREHISTORIC_KEYSTONE.get());
            event.accept(MODERN_KEYSTONE.get());
            event.accept(FUTURE_KEYSTONE.get());
            event.accept(FLORA_SAMPLE.get());
            event.accept(SEED_SAMPLE.get());
            event.accept(FAUNA_SAMPLE.get());
            event.accept(ANCIENT_FAUNA_SAMPLE.get());
            event.accept(GENESIS_ARCHIVE.get());
            event.accept(CONSCIOUSNESS_ARCHIVE.get());
        }
    }
}
