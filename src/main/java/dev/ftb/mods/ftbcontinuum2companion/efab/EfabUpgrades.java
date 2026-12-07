package dev.ftb.mods.ftbcontinuum2companion.efab;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.List;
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
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class EfabUpgrades {
    public static final DeferredBlock<Block> TEMPORAL_LATTICE = CompanionRegistries.BLOCKS.register(
            "temporal_lattice",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(5.0F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 5)
                    .sound(SoundType.COPPER)));

    public static final DeferredItem<BlockItem> TEMPORAL_LATTICE_ITEM = CompanionRegistries.ITEMS.register(
            "temporal_lattice", () -> new BlockItem(TEMPORAL_LATTICE.get(), new Item.Properties().rarity(Rarity.RARE)) {
                @Override
                public void appendHoverText(
                        ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                    describe(this, tooltip);
                }
            });

    public static final DeferredItem<Item> MODERN_ERA_RESONATOR = CompanionRegistries.ITEMS.register(
            "modern_era_resonator",
            () ->
                    new Item(new Item.Properties()
                            .stacksTo(16)
                            .rarity(Rarity.EPIC)
                            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)) {
                        @Override
                        public void appendHoverText(
                                ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                            describe(this, tooltip);
                        }
                    });

    public static final DeferredBlock<Block> PENROSE_LATTICE = CompanionRegistries.BLOCKS.register(
            "penrose_lattice",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(5.0F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 9)
                    .sound(SoundType.AMETHYST)));

    public static final DeferredItem<BlockItem> PENROSE_LATTICE_ITEM = CompanionRegistries.ITEMS.register(
            "penrose_lattice", () -> new BlockItem(PENROSE_LATTICE.get(), new Item.Properties().rarity(Rarity.EPIC)) {
                @Override
                public void appendHoverText(
                        ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                    describe(this, tooltip);
                }
            });

    public static final DeferredItem<Item> PENROSE_RESONATOR = CompanionRegistries.ITEMS.register(
            "penrose_resonator",
            () ->
                    new Item(new Item.Properties()
                            .stacksTo(1)
                            .rarity(Rarity.EPIC)
                            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)) {
                        @Override
                        public void appendHoverText(
                                ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                            describe(this, tooltip);
                        }
                    });

    private EfabUpgrades() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(EfabUpgrades::buildCreativeTabs);
    }

    private static void describe(Item item, List<Component> tooltip) {
        tooltip.add(Component.translatable(item.getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(TEMPORAL_LATTICE_ITEM.get());
            event.accept(MODERN_ERA_RESONATOR.get());
            event.accept(PENROSE_LATTICE_ITEM.get());
            event.accept(PENROSE_RESONATOR.get());
        }
    }
}
