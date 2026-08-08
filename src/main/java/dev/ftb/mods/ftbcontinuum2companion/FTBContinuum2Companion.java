package dev.ftb.mods.ftbcontinuum2companion;

import dev.ftb.mods.ftbcontinuum2companion.client.TimeVaultClient;
import dev.ftb.mods.ftbcontinuum2companion.command.CompanionCommands;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVault;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.BiolithDimensions;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.CompanionWorldgen;

import net.minecraft.resources.ResourceLocation;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(FTBContinuum2Companion.MOD_ID)
public class FTBContinuum2Companion {
    public static final String MOD_ID = "ftbcontinuum2companion";

    private static final Logger LOGGER = LoggerFactory.getLogger(FTBContinuum2Companion.class);

    public FTBContinuum2Companion(IEventBus eventBus, ModContainer container) {
        CompanionConfig.register(container);
        XycraftBioResin.init(eventBus);
        GregTechDimensionMarkers.register(eventBus);
        GregTechOreVeinLayers.register();
        CompanionWorldgen.init(eventBus);
        BiolithDimensions.init();
        TimeVault.init(eventBus);
        CompanionCommands.init();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            TimeVaultClient.init(eventBus);
            eventBus.<FMLClientSetupEvent>addListener(event -> clientSetup(event, eventBus));
        }
    }

    private void clientSetup(FMLClientSetupEvent event, IEventBus eventBus) {
        // Client init
        ResearchdJoinMessage.disable();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
