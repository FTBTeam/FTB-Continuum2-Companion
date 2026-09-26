package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.justdirethings;

import com.direwolf20.justdirethings.common.blockentities.PlayerAccessorBE;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PlayerAccessorBE.class, remap = false)
public abstract class PlayerAccessorBEMixin {
    @Inject(method = "isValidDim", at = @At("HEAD"), cancellable = true)
    private void continuum2$blockCrossEraPlayer(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (player != null
                && EraChecks.gateBlocked(
                        CompanionConfig.justDireThingsEraGate(),
                        ((BlockEntity) (Object) this).getLevel(),
                        player.level())) {
            cir.setReturnValue(false);
        }
    }
}
