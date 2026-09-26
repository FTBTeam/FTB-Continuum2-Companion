package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.xnet;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import mcjty.xnet.modules.wireless.blocks.TileEntityWirelessRouter;
import mcjty.xnet.multiblock.XNetWirelessChannels;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TileEntityWirelessRouter.class, remap = false)
public abstract class WirelessRouterMixin {
    @Inject(
            method = "inRange(Lmcjty/xnet/modules/wireless/blocks/TileEntityWirelessRouter;)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void continuum2$blockCrossEraRouter(TileEntityWirelessRouter other, CallbackInfoReturnable<Boolean> cir) {
        if (other != null
                && EraChecks.gateBlocked(CompanionConfig.xnetEraGate(), continuum2$level(), other.getLevel())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "inRange(Lmcjty/xnet/multiblock/XNetWirelessChannels$WirelessRouterInfo;)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void continuum2$blockCrossEraRouterInfo(
            XNetWirelessChannels.WirelessRouterInfo info, CallbackInfoReturnable<Boolean> cir) {
        if (info != null
                && info.getCoordinate() != null
                && EraChecks.gateBlocked(
                        CompanionConfig.xnetEraGate(),
                        continuum2$level(),
                        info.getCoordinate().dimension())) {
            cir.setReturnValue(false);
        }
    }

    @Unique
    private Level continuum2$level() {
        return ((BlockEntity) (Object) this).getLevel();
    }
}
