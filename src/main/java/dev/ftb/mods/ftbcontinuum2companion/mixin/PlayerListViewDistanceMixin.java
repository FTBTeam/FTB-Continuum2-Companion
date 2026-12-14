package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.travel.DimensionViewDistance;
import java.util.Map;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheRadiusPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerList.class)
public abstract class PlayerListViewDistanceMixin {
    @WrapOperation(
            method = "setViewDistance",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/players/PlayerList;broadcastAll(Lnet/minecraft/network/protocol/Packet;)V"))
    private void continuum2$sendDimensionRadius(PlayerList players, Packet<?> packet, Operation<Void> original) {
        Map<ResourceKey<Level>, Integer> overrides = DimensionViewDistance.overrides();
        if (overrides.isEmpty() || !(packet instanceof ClientboundSetChunkCacheRadiusPacket)) {
            original.call(players, packet);
            return;
        }
        for (ServerPlayer player : players.getPlayers()) {
            Integer distance = overrides.get(player.level().dimension());
            player.connection.send(distance == null ? packet : new ClientboundSetChunkCacheRadiusPacket(distance));
        }
    }

    @WrapOperation(
            method = "setViewDistance",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerChunkCache;setViewDistance(I)V"))
    private void continuum2$setDimensionRadius(ServerChunkCache chunks, int distance, Operation<Void> original) {
        int effective =
                DimensionViewDistance.overrides().getOrDefault(chunks.getLevel().dimension(), distance);
        original.call(chunks, effective);
    }
}
