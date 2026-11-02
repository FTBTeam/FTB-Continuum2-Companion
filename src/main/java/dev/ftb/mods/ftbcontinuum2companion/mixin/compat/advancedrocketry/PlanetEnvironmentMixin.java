package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.advancedrocketry;

import advRocketry.life.SpaceBreathing;
import advRocketry.life.SpaceSuitItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ftb.mods.ftbcontinuum2companion.augment.AugmentAttributes;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "advRocketry.life.PlanetEnvironment", remap = false)
public abstract class PlanetEnvironmentMixin {
    @WrapOperation(
            method = "applyAtmosphere",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "LadvRocketry/life/SpaceSuitItem;consumeGas(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/tags/TagKey;I)I"))
    private static int continuum2$cosmicSuit(
            SpaceSuitItem suit,
            ItemStack armor,
            TagKey<Fluid> gas,
            int amount,
            Operation<Integer> original,
            @Local(argsOnly = true) LivingEntity living) {
        if (living instanceof Player player && saves(player) && suit.oxygen(armor) > 0) {
            return amount;
        }
        return original.call(suit, armor, gas, amount);
    }

    @WrapOperation(
            method = "applyAtmosphere",
            at =
                    @At(
                            value = "INVOKE",
                            target = "LadvRocketry/life/SpaceBreathing;consume(Lnet/minecraft/world/item/ItemStack;)Z"))
    private static boolean continuum2$cosmicSealed(
            ItemStack armor, Operation<Boolean> original, @Local(argsOnly = true) LivingEntity living) {
        if (living instanceof Player player && saves(player) && SpaceBreathing.air(armor) > 0) {
            return true;
        }
        return original.call(armor);
    }

    private static boolean saves(Player player) {
        double efficiency = Math.min(0.5, AugmentAttributes.value(player, AugmentAttributes.OXYGEN_EFFICIENCY));
        return efficiency > 0 && player.getRandom().nextDouble() < efficiency;
    }
}
