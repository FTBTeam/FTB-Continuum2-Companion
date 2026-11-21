package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class ContinuumTierContent {
    public static final DeferredBlock<Block> IV_MACHINE_HULL = CompanionRegistries.BLOCKS.register(
            "iv_machine_hull",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(4.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)));

    public static final DeferredItem<BlockItem> IV_MACHINE_HULL_ITEM =
            CompanionRegistries.ITEMS.registerSimpleBlockItem(IV_MACHINE_HULL);

    public static final DeferredItem<Item> IV_UPGRADE = CompanionRegistries.ITEMS.registerSimpleItem("iv_upgrade");

    public static final DeferredItem<Item> IV_CIRCUIT = CompanionRegistries.ITEMS.registerSimpleItem("iv_circuit");
    public static final DeferredItem<Item> ENDERIC_PROCESSOR =
            CompanionRegistries.ITEMS.registerSimpleItem("enderic_processor");

    private ContinuumTierContent() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ContinuumTierContent::buildCreativeTabs);
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(IV_MACHINE_HULL_ITEM.get());
            event.accept(IV_UPGRADE.get());
            event.accept(IV_CIRCUIT.get());
            event.accept(ENDERIC_PROCESSOR.get());
        }
    }
}
