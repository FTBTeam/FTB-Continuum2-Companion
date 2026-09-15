package dev.ftb.mods.ftbcontinuum2companion.compat.immersiveengineering;

import blusunrize.immersiveengineering.api.multiblocks.MultiblockHandler;
import blusunrize.immersiveengineering.api.multiblocks.blocks.MultiblockRegistration;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.ShelfLogic;
import blusunrize.immersiveengineering.common.register.IEBlocks;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * A second Crate Storage Shelf built from the Cast Iron catwalk and fence instead of the steel ones.
 * It reuses Immersive Engineering's {@link ShelfLogic} wholesale, so the inventory, the GUI (opened
 * straight from {@code IEMenuTypes.SHELF}) and the crate rendering behave exactly like IE's.
 */
public final class CastIronShelf {
    private static final List<Consumer<IEventBus>> PENDING_BUS_REGISTRATIONS = new ArrayList<>();

    public static final MultiblockRegistration<ShelfLogic.State> REGISTRATION =
        MultiblockRegistration.builder(new ShelfLogic(), id("cast_iron_shelf"))
            .defaultBEs(CompanionRegistries.BLOCK_ENTITY_TYPES)
            .defaultBlock(
                CompanionRegistries.BLOCKS,
                CompanionRegistries.ITEMS,
                IEBlocks.METAL_PROPERTIES_NO_OCCLUSION.get())
            .structure(() -> CastIronShelf.MULTIBLOCK)
            .notMirrored()
            .build(PENDING_BUS_REGISTRATIONS::add);

    public static final CastIronShelfMultiblock MULTIBLOCK = new CastIronShelfMultiblock();

    private CastIronShelf() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, path);
    }

    public static Item blockItem() {
        return REGISTRATION.blockItem().get();
    }

    public static void init(IEventBus modBus) {
        PENDING_BUS_REGISTRATIONS.forEach(registration -> registration.accept(modBus));
        PENDING_BUS_REGISTRATIONS.clear();
        modBus.addListener(CastIronShelf::commonSetup);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> MultiblockHandler.registerMultiblock(MULTIBLOCK));
    }
}
