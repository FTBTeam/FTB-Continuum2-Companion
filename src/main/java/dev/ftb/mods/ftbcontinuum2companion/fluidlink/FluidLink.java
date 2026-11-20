package dev.ftb.mods.ftbcontinuum2companion.fluidlink;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class FluidLink {
    public static final DeferredBlock<FluidLinkBlock> BLOCK = CompanionRegistries.BLOCKS.register(
            "fluid_link",
            () -> new FluidLinkBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final DeferredItem<BlockItem> ITEM = CompanionRegistries.ITEMS.registerSimpleBlockItem(BLOCK);

    public static final Supplier<BlockEntityType<FluidLinkBlockEntity>> BLOCK_ENTITY =
            CompanionRegistries.BLOCK_ENTITY_TYPES.register(
                    "fluid_link",
                    () -> BlockEntityType.Builder.of(FluidLinkBlockEntity::new, BLOCK.get())
                            .build(null));

    private FluidLink() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(FluidLink::registerCapabilities);
        modBus.addListener(FluidLink::buildCreativeTabs);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK, BLOCK_ENTITY.get(), (blockEntity, side) -> blockEntity.fluidHandler());
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ITEM.get());
        }
    }
}
