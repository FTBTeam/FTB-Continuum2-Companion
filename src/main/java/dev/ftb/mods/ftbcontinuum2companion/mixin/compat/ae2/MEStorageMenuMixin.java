package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.ae2;

import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import appeng.menu.me.common.MEStorageMenu;

import dev.ftb.mods.ftbcontinuum2companion.compat.ae2.AeEraGate;
import dev.ftb.mods.ftbcontinuum2companion.compat.ae2.EraFilteredMEStorage;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;

import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MEStorageMenu.class, remap = false)
public abstract class MEStorageMenuMixin {
    @Shadow
    @Final
    @Mutable
    protected MEStorage storage;

    @Unique
    private Era continuum2$viewerEra;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void continuum2$applyEraGate(CallbackInfo ci) {
        Player player = ((MEStorageMenu) (Object) this).getPlayer();
        if (player == null || player.level().isClientSide() || !AeEraGate.enabled()) {
            return;
        }
        if (this.storage instanceof EraFilteredMEStorage) {
            return;
        }
        Era era = AeEraGate.viewerEra(player.level()).orElse(null);
        if (era == null || AeEraGate.isUnrestricted(era)) {
            return;
        }
        this.continuum2$viewerEra = era;
        this.storage = new EraFilteredMEStorage(this.storage, era);
    }

    @Inject(method = "isKeyVisible", at = @At("HEAD"), cancellable = true)
    private void continuum2$hideEraLockedKeys(AEKey key, CallbackInfoReturnable<Boolean> cir) {
        if (continuum2$viewerEra != null && !AeEraGate.isAnomaly(key)
            && AeEraGate.isLocked(key, continuum2$viewerEra)) {
            cir.setReturnValue(false);
        }
    }
}
