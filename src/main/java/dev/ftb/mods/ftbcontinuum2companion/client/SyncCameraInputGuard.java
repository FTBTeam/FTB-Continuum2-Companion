package dev.ftb.mods.ftbcontinuum2companion.client;

import com.breakinblocks.neosync.common.entity.PersistentCameraEntity;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class SyncCameraInputGuard {
    private SyncCameraInputGuard() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(SyncCameraInputGuard::onInteraction);
    }

    private static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (Minecraft.getInstance().getCameraEntity() instanceof PersistentCameraEntity) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }
}
