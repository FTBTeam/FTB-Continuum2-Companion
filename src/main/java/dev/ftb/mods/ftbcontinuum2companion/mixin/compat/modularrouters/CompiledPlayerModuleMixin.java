package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modularrouters;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.logic.compiled.CompiledPlayerModule;

import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CompiledPlayerModule.class, remap = false)
public abstract class CompiledPlayerModuleMixin {
    @Inject(method = "isDimensionBlacklisted", at = @At("HEAD"), cancellable = true)
    private void continuum2$blockCrossEraPlayer(ModularRouterBlockEntity router, Player player,
                                                CallbackInfoReturnable<Boolean> cir) {
        if (router != null && player != null && EraChecks.gateBlocked(CompanionConfig.modularRoutersEraGate(),
            router.getLevel(), player.level())) {
            cir.setReturnValue(true);
        }
    }
}
