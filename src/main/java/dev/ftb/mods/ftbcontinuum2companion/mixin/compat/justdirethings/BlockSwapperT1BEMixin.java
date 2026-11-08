package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.justdirethings;

import com.direwolf20.justdirethings.common.blockentities.BlockSwapperT1BE;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BlockSwapperT1BE.class, remap = false)
public abstract class BlockSwapperT1BEMixin {
    @Inject(method = "swapBlock", at = @At("HEAD"), cancellable = true)
    private void continuum2$onlySwapForward(
            BlockPos pos,
            BlockSwapperT1BE partner,
            ServerLevel partnerLevel,
            FakePlayer thisPlayer,
            FakePlayer partnerPlayer,
            CallbackInfo ci) {
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (level == null || !EraChecks.gateBlocked(CompanionConfig.justDireThingsEraGate(), level, partnerLevel)) {
            return;
        }
        Optional<Era> here = TimeVaultEras.eraFor(level);
        Optional<Era> there = TimeVaultEras.eraFor(partnerLevel);
        if (here.isEmpty() || there.isEmpty()) {
            ci.cancel();
            return;
        }
        BlockPos partnerPos = partner.getWorldPos(((BlockSwapperT1BE) (Object) this).getRelativePos(pos));
        BlockState comingBack = there.get().order() > here.get().order()
                ? partnerLevel.getBlockState(partnerPos)
                : level.getBlockState(pos);
        if (!comingBack.isAir()) {
            ci.cancel();
        }
    }

    @Inject(method = "swapEntity", at = @At("HEAD"), cancellable = true)
    private void continuum2$keepEntitiesInTheirEra(
            Entity entity, BlockSwapperT1BE partner, ServerLevel destination, CallbackInfo ci) {
        if (EraChecks.gateBlocked(CompanionConfig.justDireThingsEraGate(), entity.level(), destination)) {
            ci.cancel();
        }
    }
}
