package dev.ftb.mods.ftbcontinuum2companion.compat;

import blusunrize.immersiveengineering.api.multiblocks.MultiblockHandler;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ImmersiveMultiblockGate {
    private static final Logger LOGGER = LoggerFactory.getLogger(ImmersiveMultiblockGate.class);

    private static final Set<ResourceLocation> REFUSED = Set.of(
            ResourceLocation.fromNamespaceAndPath("immersiveengineering", "multiblocks/excavator"),
            ResourceLocation.fromNamespaceAndPath("immersiveengineering", "multiblocks/bucket_wheel"));

    private ImmersiveMultiblockGate() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(MultiblockHandler.MultiblockFormEvent.class, ImmersiveMultiblockGate::onForm);
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, event -> check());
    }

    private static void check() {
        List<ResourceLocation> unknown = REFUSED.stream()
                .filter(name -> MultiblockHandler.getByUniqueName(name) == null)
                .sorted()
                .toList();
        if (unknown.isEmpty()) {
            LOGGER.info(
                    "[continuum2] refusing {} Immersive Engineering multiblock(s) with nothing to work on",
                    REFUSED.size());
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
        if (!REFUSED.contains(event.getMultiblock().getUniqueName())) {
            return;
        }
        event.setCanceled(true);
        if (event.getEntity() instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("ftb.immersiveengineering.no_mineral_veins"), true);
        }
    }
}
