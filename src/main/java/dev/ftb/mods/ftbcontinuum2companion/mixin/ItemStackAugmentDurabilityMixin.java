package dev.ftb.mods.ftbcontinuum2companion.mixin;

import dev.ftb.mods.ftbcontinuum2companion.augment.AugmentSurvival;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemStack.class)
public abstract class ItemStackAugmentDurabilityMixin {
    @ModifyVariable(
            method =
                    "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0)
    private int continuum2$augmentDurability(
            int damage, int originalDamage, ServerLevel level, @Nullable LivingEntity entity, Consumer<Item> onBreak) {
        return AugmentSurvival.adjustDurability((ItemStack) (Object) this, damage, entity);
    }
}
