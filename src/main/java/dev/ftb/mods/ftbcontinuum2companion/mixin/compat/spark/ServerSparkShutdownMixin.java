package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.spark;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "me.lucko.spark.neoforge.plugin.NeoForgeServerSparkPlugin", remap = false)
public abstract class ServerSparkShutdownMixin {
    @Shadow
    @Final
    private MinecraftServer server;

    @Shadow
    public abstract void disable();

    // Normal shutdown unregisters this plugin. A server tick crash skips ServerStoppingEvent.
    @Unique
    @SubscribeEvent
    public void continuum2$stopAfterCrash(ServerStoppedEvent event) {
        if (event.getServer() == server) {
            disable();
        }
    }
}
