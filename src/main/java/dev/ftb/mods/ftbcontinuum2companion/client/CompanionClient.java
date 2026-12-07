package dev.ftb.mods.ftbcontinuum2companion.client;

import dev.ftb.mods.ftbcontinuum2companion.admin.AdminSuperCoil;
import dev.ftb.mods.ftbcontinuum2companion.client.augment.AugmentClient;
import dev.ftb.mods.ftbcontinuum2companion.client.dino.GallimimusRenderer;
import dev.ftb.mods.ftbcontinuum2companion.client.dino.RiderLean;
import dev.ftb.mods.ftbcontinuum2companion.client.gui.AdminSuperCoilScreen;
import dev.ftb.mods.ftbcontinuum2companion.client.gui.TimeVaultScreen;
import dev.ftb.mods.ftbcontinuum2companion.client.sky.FutureHubSky;
import dev.ftb.mods.ftbcontinuum2companion.client.variant.VariantRenderTypes;
import dev.ftb.mods.ftbcontinuum2companion.client.variant.VariantRenderer;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.client.RealityFabricatorClient;
import dev.ftb.mods.ftbcontinuum2companion.dino.Dinosaurs;
import dev.ftb.mods.ftbcontinuum2companion.fluidlink.FluidLink;
import dev.ftb.mods.ftbcontinuum2companion.fluidlink.FluidLinkBlock;
import dev.ftb.mods.ftbcontinuum2companion.fluidlink.client.FluidLinkRenderer;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVault;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVaultBlock;
import dev.ftb.mods.ftbcontinuum2companion.tori.Tori;
import dev.ftb.mods.ftbcontinuum2companion.tori.client.MeteorRenderer;
import dev.ftb.mods.ftbcontinuum2companion.tori.client.ToriRenderer;
import dev.ftb.mods.ftbcontinuum2companion.tori.client.ToriScreen;
import dev.ftb.mods.ftbcontinuum2companion.variant.Variants;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

public final class CompanionClient {
    private CompanionClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(CompanionClient::registerScreens);
        modBus.addListener(CompanionClient::registerRenderers);
        modBus.addListener(CompanionClient::registerItemProperties);
        if (ModList.get().isLoaded("modern_industrialization")) {
            modBus.addListener(CompanionClient::registerMachineRenderers);
        }
        modBus.addListener(CompanionClient::registerBlockColors);
        modBus.addListener(CompanionClient::registerItemColors);
        modBus.addListener(VariantRenderTypes::registerShaders);
        modBus.addListener(FutureHubSky::registerShaders);
        modBus.addListener(FutureHubSky::registerEffects);
        RiderLean.init();
        FirepitBuildPreview.init();
        dev.ftb.mods.ftbcontinuum2companion.client.variant.HologramSkins.init();
        modBus.addListener(dev.ftb.mods.ftbcontinuum2companion.client.virus.VirusOverlay::registerShaders);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                dev.ftb.mods.ftbcontinuum2companion.client.virus.VirusOverlay::render);
        IndicatorTooltips.init();
        if (ModList.get().isLoaded("oritech")) {
            AugmentClient.init(modBus);
        }
        if (ModList.get().isLoaded("neosync")) {
            SyncCameraInputGuard.init();
        }
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(TimeVault.TIME_VAULT_MENU.get(), TimeVaultScreen::new);
        event.register(AdminSuperCoil.MENU.get(), AdminSuperCoilScreen::new);
        event.register(Tori.MENU.get(), ToriScreen::new);
    }

    private static void registerItemProperties(FMLClientSetupEvent event) {
        ResourceLocation frequency = ResourceLocation.fromNamespaceAndPath("continuum2", "frequency");
        event.enqueueWork(() -> TimeVault.VAULT_ITEMS
                .values()
                .forEach(item -> ItemProperties.register(
                        item.get(), frequency, (stack, level, entity, seed) -> switch (TimeVaultBlock.frequencyOf(
                                stack)) {
                            case BLUE -> 0.0F;
                            case GREEN -> 0.5F;
                            case RED -> 1.0F;
                        })));
    }

    private static void registerMachineRenderers(FMLClientSetupEvent event) {
        event.enqueueWork(RealityFabricatorClient::register);
    }

    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register(
                (state, level, pos, tintIndex) -> tintIndex == 0 && state.hasProperty(FluidLinkBlock.CHANNEL)
                        ? state.getValue(FluidLinkBlock.CHANNEL).getTextureDiffuseColor()
                        : -1,
                FluidLink.BLOCK.get());
    }

    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(
                (stack, tintIndex) ->
                        tintIndex == 0 ? FluidLinkBlock.channelOf(stack).getTextureDiffuseColor() : -1,
                FluidLink.ITEM.get());
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Tori.METEOR_ENTITY.get(), MeteorRenderer::new);
        event.registerBlockEntityRenderer(Tori.BLOCK_ENTITY.get(), ToriRenderer::new);
        event.registerBlockEntityRenderer(FluidLink.BLOCK_ENTITY.get(), FluidLinkRenderer::new);
        event.registerEntityRenderer(Dinosaurs.GALLIMIMUS.get(), GallimimusRenderer::new);
        event.registerEntityRenderer(Variants.MULTIDIMENSIONAL_VARIANT.get(), VariantRenderer::new);
        dev.ftb.mods.ftbcontinuum2companion.client.drone.DroneRenderers.register(event);
        dev.ftb.mods.ftbcontinuum2companion.client.drone.RobotRenderers.register(event);
        event.registerEntityRenderer(
                dev.ftb.mods.ftbcontinuum2companion.incursion.IncursionContent.TEMPORAL_VARIANT.get(),
                dev.ftb.mods.ftbcontinuum2companion.client.variant.TemporalVariantRenderer::new);
    }
}
