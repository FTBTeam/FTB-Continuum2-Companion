package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.advancedperipherals;

import de.srendi.advancedperipherals.common.blocks.blockentities.InventoryManagerEntity;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = InventoryManagerEntity.class, remap = false)
public abstract class InventoryManagerEntityMixin {
    @Inject(method = "getOwnerPlayer", at = @At("RETURN"), cancellable = true)
    private void continuum2$hideCrossEraOwner(CallbackInfoReturnable<Player> cir) {
        Player owner = cir.getReturnValue();
        if (owner != null
                && EraChecks.gateBlocked(
                        CompanionConfig.advancedPeripheralsEraGate(),
                        ((BlockEntity) (Object) this).getLevel(),
                        owner.level())) {
            cir.setReturnValue(null);
        }
    }
}
