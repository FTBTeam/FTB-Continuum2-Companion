package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.pneumaticcraft;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;

import me.desht.pneumaticcraft.common.block.entity.utility.AerialInterfaceBlockEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AerialInterfaceBlockEntity.class, remap = false)
public abstract class AerialInterfaceMixin {
    @Inject(method = "isDimensionBlacklisted", at = @At("HEAD"), cancellable = true)
    private static void continuum2$blockCrossEraPlayer(ServerLevel level, ServerPlayer player,
                                                       CallbackInfoReturnable<Boolean> cir) {
        if (player != null && EraChecks.gateBlocked(CompanionConfig.pneumaticCraftEraGate(), level, player.level())) {
            cir.setReturnValue(true);
        }
    }
}
