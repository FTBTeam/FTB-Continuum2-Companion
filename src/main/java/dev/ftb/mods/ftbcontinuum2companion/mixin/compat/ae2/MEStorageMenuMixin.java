package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.ae2;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.menu.me.common.MEStorageMenu;
import dev.ftb.mods.ftbcontinuum2companion.compat.ae2.AeEraGate;
import dev.ftb.mods.ftbcontinuum2companion.compat.ae2.EraFilteredMEStorage;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MEStorageMenu.class, remap = false)
public abstract class MEStorageMenuMixin {
    @Shadow
    @Final
    @Mutable
    protected MEStorage storage;

    @Unique
    private boolean continuum2$reportedUnwrapped;

    @Unique
    @Nullable
    private Era continuum2$activeEra() {
        if (!AeEraGate.enabled()) {
            return null;
        }
        Player player = ((MEStorageMenu) (Object) this).getPlayer();
        if (player == null || player.level().isClientSide()) {
            return null;
        }
        Era era = AeEraGate.viewerEra(player.level()).orElse(null);
        return era == null || AeEraGate.isUnrestricted(era) ? null : era;
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void continuum2$applyEraGate(CallbackInfo ci) {
        if (this.storage instanceof EraFilteredMEStorage) {
            return;
        }
        Era era = continuum2$activeEra();
        if (era != null) {
            this.storage = new EraFilteredMEStorage(this.storage, era);
        }
    }

    @Redirect(
            method = "broadcastChanges",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lappeng/api/storage/MEStorage;getAvailableStacks()Lappeng/api/stacks/KeyCounter;"))
    private KeyCounter continuum2$filterAvailableStacks(MEStorage storage) {
        if (storage instanceof EraFilteredMEStorage) {
            return storage.getAvailableStacks();
        }
        Era era = continuum2$activeEra();
        if (era == null) {
            return storage.getAvailableStacks();
        }
        if (!continuum2$reportedUnwrapped) {
            continuum2$reportedUnwrapped = true;
            AeEraGate.reportUnwrappedMenu(
                    getClass().getName(), storage.getClass().getName(), era);
        }
        KeyCounter filtered = new KeyCounter();
        new EraFilteredMEStorage(storage, era).getAvailableStacks(filtered);
        return filtered;
    }

    @Inject(method = "isKeyVisible", at = @At("HEAD"), cancellable = true)
    private void continuum2$hideEraLockedKeys(AEKey key, CallbackInfoReturnable<Boolean> cir) {
        if (AeEraGate.isAnomaly(key)) {
            return;
        }
        Era era = continuum2$activeEra();
        if (era != null && AeEraGate.isLocked(key, era)) {
            cir.setReturnValue(false);
        }
    }
}
