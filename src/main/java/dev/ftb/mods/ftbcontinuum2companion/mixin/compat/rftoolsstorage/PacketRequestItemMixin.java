package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.rftoolsstorage;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;

import mcjty.rftoolsstorage.modules.scanner.network.PacketRequestItem;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import net.neoforged.neoforge.network.handling.IPayloadContext;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PacketRequestItem.class, remap = false)
public abstract class PacketRequestItemMixin {
    @Shadow
    public abstract ResourceKey<Level> dimensionId();

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void continuum2$blockCrossEraRequest(IPayloadContext context, CallbackInfo ci) {
        if (!CompanionConfig.rftoolsStorageEraGate()) {
            return;
        }
        Player player = context.player();
        if (player != null && EraChecks.crossesEras(player.level(), this.dimensionId())) {
            player.displayClientMessage(Component.translatable(EraChecks.BLOCKED_KEY), true);
            ci.cancel();
        }
    }
}
