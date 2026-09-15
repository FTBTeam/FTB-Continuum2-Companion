package dev.ftb.mods.ftbcontinuum2companion.compat.immersiveengineering;

import blusunrize.immersiveengineering.common.blocks.generic.CatwalkBlock;
import blusunrize.immersiveengineering.common.blocks.generic.CatwalkStairsBlock;
import blusunrize.immersiveengineering.common.register.IEBlocks;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Cast Iron counterparts of Immersive Engineering's steel catwalk and fence family. The blocks are
 * IE's own classes, so shapes, railing toggling and hammer interaction match the steel set exactly;
 * only the textures differ.
 */
public final class CastIronDecoration {
    private static BlockBehaviour.Properties metalProperties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .sound(SoundType.METAL)
            .strength(3.0F, 15.0F)
            .requiresCorrectToolForDrops()
            .isViewBlocking((state, level, pos) -> false);
    }

    public static final DeferredBlock<CatwalkBlock> CATWALK =
        CompanionRegistries.BLOCKS.register("cast_iron_catwalk", () ->
            new CatwalkBlock(IEBlocks.METAL_PROPERTIES_NO_OCCLUSION.get(), true));

    public static final DeferredBlock<CatwalkStairsBlock> CATWALK_STAIRS =
        CompanionRegistries.BLOCKS.register("cast_iron_catwalk_stairs", () ->
            new CatwalkStairsBlock(IEBlocks.METAL_PROPERTIES_NO_OCCLUSION.get(), true));

    public static final DeferredBlock<FenceBlock> FENCE =
        CompanionRegistries.BLOCKS.register("cast_iron_fence", () -> new FenceBlock(metalProperties()));

    public static final DeferredBlock<FenceGateBlock> FENCE_GATE =
        CompanionRegistries.BLOCKS.register("cast_iron_fence_gate", () -> new FenceGateBlock(
            metalProperties(), SoundEvents.COPPER_DOOR_OPEN, SoundEvents.COPPER_DOOR_CLOSE));

    public static final DeferredItem<BlockItem> CATWALK_ITEM = CompanionRegistries.ITEMS.registerSimpleBlockItem(CATWALK);
    public static final DeferredItem<BlockItem> CATWALK_STAIRS_ITEM = CompanionRegistries.ITEMS.registerSimpleBlockItem(CATWALK_STAIRS);
    public static final DeferredItem<BlockItem> FENCE_ITEM = CompanionRegistries.ITEMS.registerSimpleBlockItem(FENCE);
    public static final DeferredItem<BlockItem> FENCE_GATE_ITEM = CompanionRegistries.ITEMS.registerSimpleBlockItem(FENCE_GATE);

    private CastIronDecoration() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(CastIronDecoration::buildCreativeTabs);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            CastIronDecorationClient.init(modBus);
        }
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(CATWALK_ITEM);
            event.accept(CATWALK_STAIRS_ITEM);
            event.accept(FENCE_ITEM);
            event.accept(FENCE_GATE_ITEM);
            event.accept(CastIronShelf.blockItem());
        }
    }
}
