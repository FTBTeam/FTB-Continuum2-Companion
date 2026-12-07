package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.hephaestustools;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.titammods.hephaestus_tools.effect.types.PullItemsEffect;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PullItemsEffect.class, remap = false)
public class PullItemsEffectClimbMixin {
    @Unique
    private static final double CONTINUUM2$HOP = 0.42;

    @WrapOperation(
            method = "inventoryTick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/item/ItemEntity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private void continuum2$climbSteps(ItemEntity item, Vec3 motion, Operation<Void> original) {
        if (item.onGround() && item.horizontalCollision && motion.y < CONTINUUM2$HOP) {
            motion = new Vec3(motion.x, CONTINUUM2$HOP, motion.z);
        }
        original.call(item, motion);
    }
}
