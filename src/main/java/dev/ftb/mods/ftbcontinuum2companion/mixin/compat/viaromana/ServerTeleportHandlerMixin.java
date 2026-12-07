package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.viaromana;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.rasanovum.viaromana.network.packets.TeleportRequestC2S;
import net.rasanovum.viaromana.path.Node;
import net.rasanovum.viaromana.teleport.ServerTeleportHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerTeleportHandler.class, remap = false)
public abstract class ServerTeleportHandlerMixin {
    @Shadow
    @Final
    private static Map<UUID, Node> activeTeleports;

    @Shadow
    @Final
    private static Map<UUID, Long> teleportStartTimes;

    @Unique
    private static final Map<UUID, ResourceKey<Level>> continuum2$origins = new ConcurrentHashMap<>();

    @Inject(method = "handleTeleportRequest", at = @At("HEAD"))
    private static void continuum2$recordOrigin(TeleportRequestC2S packet, ServerPlayer player, CallbackInfo ci) {
        continuum2$origins.put(player.getUUID(), player.level().dimension());
    }

    @Inject(method = "executeTeleportation", at = @At("HEAD"), cancellable = true)
    private static void continuum2$sameDimensionOnly(ServerPlayer player, Node node, CallbackInfo ci) {
        UUID id = player.getUUID();
        ResourceKey<Level> origin = continuum2$origins.remove(id);
        if (origin != null && origin != player.level().dimension()) {
            activeTeleports.remove(id);
            teleportStartTimes.remove(id);
            ci.cancel();
        }
    }
}
