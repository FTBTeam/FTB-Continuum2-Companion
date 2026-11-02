package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.squatgrow;

import dev.ftb.mods.ftbcontinuum2companion.augment.AugmentAttributes;
import dev.ftb.mods.ftbcontinuum2companion.augment.AugmentCooldowns;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.wuffs.squatgrow.SquatAction", remap = false)
public abstract class SquatActionMixin {
    private static final int SQUAT_INTERVAL = 10;

    @Inject(method = "performAction", at = @At("HEAD"), cancellable = true, require = 1)
    private static void continuum2$requireAugment(Player player, CallbackInfo ci) {
        if (player.level().isClientSide()) {
            return;
        }
        if (AugmentAttributes.value(player, AugmentAttributes.SQUAT_GROW) <= 0
                || !AugmentCooldowns.tryUse(player, "squat_grow", SQUAT_INTERVAL)) {
            ci.cancel();
        }
    }
}
