package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.champions;

import dev.ftb.mods.ftbcontinuum2companion.compat.ChampionsSpawnFilter;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "top.theillusivec4.champions.common.champion.ChampionSpawnHandler", remap = false)
public class ChampionSpawnHandlerMixin {
    @Inject(method = "isEligible", at = @At("HEAD"), cancellable = true)
    private static void continuum2$hostileOnly(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!ChampionsSpawnFilter.isHostile(entity)) {
            cir.setReturnValue(false);
        }
    }
}
