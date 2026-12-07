package dev.ftb.mods.ftbcontinuum2companion.compat;

import blusunrize.immersiveengineering.api.multiblocks.MultiblockHandler;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ImmersiveMultiblockGate {
    private static final Logger LOGGER = LoggerFactory.getLogger(ImmersiveMultiblockGate.class);

    private static final Map<ResourceLocation, String> REFUSED = Map.of(
            ResourceLocation.fromNamespaceAndPath("immersiveengineering", "multiblocks/excavator"),
            "ftb.immersiveengineering.no_mineral_veins",
            ResourceLocation.fromNamespaceAndPath("immersiveengineering", "multiblocks/bucket_wheel"),
            "ftb.immersiveengineering.no_mineral_veins",
            ResourceLocation.fromNamespaceAndPath("immersiveengineering", "multiblocks/diesel_generator"),
            "ftb.immersiveengineering.no_diesel_generator",
            ResourceLocation.fromNamespaceAndPath("immersiveengineering", "multiblocks/lightning_rod"),
            "ftb.immersiveengineering.no_lightning_rod",
            ResourceLocation.fromNamespaceAndPath("immersiveengineering", "multiblocks/refinery"),
            "ftb.immersiveengineering.no_refinery",
            ResourceLocation.fromNamespaceAndPath("immersiveengineering", "multiblocks/bottling_machine"),
            "ftb.immersiveengineering.no_bottling_machine");

    private static ServerPlayer hammering;

    private ImmersiveMultiblockGate() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(MultiblockHandler.MultiblockFormEvent.class, ImmersiveMultiblockGate::onForm);
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, event -> check());
    }

    private static void check() {
        List<ResourceLocation> unknown = REFUSED.keySet().stream()
                .filter(name -> MultiblockHandler.getByUniqueName(name) == null)
                .sorted()
                .toList();
        if (unknown.isEmpty()) {
            LOGGER.info("[continuum2] refusing {} Immersive Engineering multiblock(s)", REFUSED.size());
            return;
        }
        LOGGER.error(
                "[continuum2] {} of the {} Immersive Engineering multiblock(s) this refuses are not registered "
                        + "under that name, so those are not gated: {}. Registered names: {}",
                unknown.size(),
                REFUSED.size(),
                unknown,
                MultiblockHandler.getMultiblocks().stream()
                        .map(MultiblockHandler.IMultiblock::getUniqueName)
                        .sorted()
                        .toList());
    }

    private static void onForm(MultiblockHandler.MultiblockFormEvent event) {
        if (!REFUSED.containsKey(event.getMultiblock().getUniqueName())) {
            return;
        }
        hammering = event.getEntity() instanceof ServerPlayer player ? player : null;
    }

    public static boolean refuse(MultiblockHandler.IMultiblock multiblock) {
        String message = REFUSED.get(multiblock.getUniqueName());
        if (message == null) {
            return false;
        }
        if (hammering != null) {
            hammering.displayClientMessage(Component.translatable(message), true);
            hammering = null;
        }
        return true;
    }
}
