package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.gtceu;

import java.util.UUID;

import com.gregtechceu.gtceu.common.cover.ender.AbstractEnderLinkCover;

import dev.ftb.mods.ftbcontinuum2companion.compat.gtceu.GtEnderChannels;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AbstractEnderLinkCover.class, remap = false)
public abstract class AbstractEnderLinkCoverMixin {
    @Inject(method = "getOwner", at = @At("RETURN"), cancellable = true, require = 1)
    private void continuum2$scopeChannelsByEra(CallbackInfoReturnable<UUID> cir) {
        cir.setReturnValue(GtEnderChannels.scopeOwner(this, cir.getReturnValue()));
    }
}
