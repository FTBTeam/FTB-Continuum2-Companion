package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class NetherOres {
    public static final DeferredBlock<Block> BORON_ORE = CompanionRegistries.BLOCKS.register(
            "nether_boron_ore",
            () -> new DropExperienceBlock(
                    UniformInt.of(1, 4),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.NETHER)
                            .strength(3.0F, 3.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.NETHER_ORE)));

    public static final DeferredItem<BlockItem> BORON_ORE_ITEM =
            CompanionRegistries.ITEMS.registerSimpleBlockItem(BORON_ORE);

    public static final DeferredBlock<Block> SALT_ORE = CompanionRegistries.BLOCKS.register(
            "nether_salt_ore",
            () -> new DropExperienceBlock(
                    UniformInt.of(0, 2),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.NETHER)
                            .strength(3.0F, 3.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.NETHER_ORE)));

    public static final DeferredItem<BlockItem> SALT_ORE_ITEM =
            CompanionRegistries.ITEMS.registerSimpleBlockItem(SALT_ORE);

    private NetherOres() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(NetherOres::buildCreativeTabs);
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(BORON_ORE_ITEM.get());
            event.accept(SALT_ORE_ITEM.get());
        }
    }
}
