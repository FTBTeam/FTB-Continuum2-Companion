package dev.ftb.mods.ftbcontinuum2companion;

import dev.ftb.mods.ftbcontinuum2companion.mixin.BaseFlowingFluidAccessor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class XycraftBioResin {
    public static final String XYCRAFT_MACHINES = "xycraft_machines";

    private static final ResourceLocation RESIN_STILL =
            ResourceLocation.fromNamespaceAndPath(XYCRAFT_MACHINES, "resin");
    private static final ResourceLocation RESIN_FLOWING =
            ResourceLocation.fromNamespaceAndPath(XYCRAFT_MACHINES, "flowing_resin");

    private static DeferredBlock<LiquidBlock> bioResinBlock;
    private static DeferredItem<BucketItem> bioResinBucket;

    private XycraftBioResin() {}

    public static void init(IEventBus modBus) {
        if (!ModList.get().isLoaded(XYCRAFT_MACHINES)) {
            return;
        }

        bioResinBlock = CompanionRegistries.BLOCKS.register(
                "bio_resin",
                () -> new LiquidBlock(
                        source(),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable()));

        bioResinBucket = CompanionRegistries.ITEMS.register(
                "bio_resin_bucket",
                () -> new BucketItem(
                        source(),
                        new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

        modBus.addListener(XycraftBioResin::commonSetup);
        modBus.addListener(XycraftBioResin::buildCreativeTabs);
    }

    private static FlowingFluid source() {
        return (FlowingFluid) BuiltInRegistries.FLUID.getOptional(RESIN_STILL).orElse(Fluids.EMPTY);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            attach(BuiltInRegistries.FLUID.getOptional(RESIN_STILL).orElse(Fluids.EMPTY));
            attach(BuiltInRegistries.FLUID.getOptional(RESIN_FLOWING).orElse(Fluids.EMPTY));
        });
    }

    private static void attach(Fluid fluid) {
        if (fluid instanceof BaseFlowingFluid resin) {
            BaseFlowingFluidAccessor accessor = (BaseFlowingFluidAccessor) resin;
            accessor.continuum2$setBucket(() -> bioResinBucket.get());
            accessor.continuum2$setBlock(() -> bioResinBlock.get());
        }
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(bioResinBucket.get());
        }
    }
}
