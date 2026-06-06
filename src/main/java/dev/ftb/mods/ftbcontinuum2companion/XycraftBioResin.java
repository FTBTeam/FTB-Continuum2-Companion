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
import net.neoforged.neoforge.registries.DeferredRegister;

public final class XycraftBioResin {
    public static final String XYCRAFT_MACHINES = "xycraft_machines";
    public static final String NAMESPACE = "continuum2";

    private static final ResourceLocation RESIN_STILL = ResourceLocation.fromNamespaceAndPath(XYCRAFT_MACHINES, "resin");
    private static final ResourceLocation RESIN_FLOWING = ResourceLocation.fromNamespaceAndPath(XYCRAFT_MACHINES, "flowing_resin");

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NAMESPACE);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NAMESPACE);

    public static DeferredBlock<LiquidBlock> BIO_RESIN_BLOCK;
    public static DeferredItem<BucketItem> BIO_RESIN_BUCKET;

    private XycraftBioResin() {
    }

    public static void init(IEventBus modBus) {
        if (!ModList.get().isLoaded(XYCRAFT_MACHINES)) {
            return;
        }

        BIO_RESIN_BLOCK = BLOCKS.register("bio_resin", () ->
            new LiquidBlock(source(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable()));

        BIO_RESIN_BUCKET = ITEMS.register("bio_resin_bucket", () ->
            new BucketItem(source(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(XycraftBioResin::commonSetup);
        modBus.addListener(XycraftBioResin::buildCreativeTabs);
    }

    private static FlowingFluid source() {
        return (FlowingFluid) BuiltInRegistries.FLUID.getOptional(RESIN_STILL).orElse(Fluids.EMPTY);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            wire(BuiltInRegistries.FLUID.getOptional(RESIN_STILL).orElse(Fluids.EMPTY));
            wire(BuiltInRegistries.FLUID.getOptional(RESIN_FLOWING).orElse(Fluids.EMPTY));
        });
    }

    private static void wire(Fluid fluid) {
        if (fluid instanceof BaseFlowingFluid resin) {
            BaseFlowingFluidAccessor accessor = (BaseFlowingFluidAccessor) resin;
            accessor.continuum2$setBucket(() -> BIO_RESIN_BUCKET.get());
            accessor.continuum2$setBlock(() -> BIO_RESIN_BLOCK.get());
        }
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(BIO_RESIN_BUCKET.get());
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(BIO_RESIN_BLOCK.get());
        }
    }
}
