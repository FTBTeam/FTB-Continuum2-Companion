package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.viaromana;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.rasanovum.viaromana.loaders.neoforge.NeoForgeServerEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = NeoForgeServerEvents.class, remap = false)
public abstract class ServerEventsShutdownMixin {
    @Shadow
    private static MinecraftServer serverInstance;

    // Via Romana clears serverInstance after its normal map save and executor shutdown.
    @Unique
    @SubscribeEvent
    private static void continuum2$stopAfterCrash(ServerStoppedEvent event) {
        if (event.getServer() == serverInstance) {
            NeoForgeServerEvents.onServerStopping(new ServerStoppingEvent(serverInstance));
        }
    }
}
