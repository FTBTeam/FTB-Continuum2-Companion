package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.blocks.forgehammer.ForgeHammerScreenHandler;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ForgeHammerScreenHandler.class, remap = false)
public abstract class ForgeHammerKeepBrokenToolMixin {
    @Unique
    private static final String continuum2$KEEP_BROKEN_NAMESPACE = "hephaestus_tools";

    @Unique
    private static boolean continuum2$keepsWhenBroken(ItemStack stack) {
        return !stack.isEmpty()
                && continuum2$KEEP_BROKEN_NAMESPACE.equals(
                        BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    @WrapOperation(
            method = "onCraft",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V"),
            require = 1)
    private void continuum2$damageWithoutBreaking(
            ItemStack stack,
            int damage,
            ServerLevel level,
            ServerPlayer player,
            Consumer<Item> onBreak,
            Operation<Void> original) {
        if (!continuum2$keepsWhenBroken(stack)) {
            original.call(stack, damage, level, player, onBreak);
            return;
        }
        if (!stack.isDamageableItem() || player.hasInfiniteMaterials()) {
            return;
        }
        int amount = stack.getItem().damageItem(stack, damage, player, item -> {});
        if (amount > 0) {
            amount = EnchantmentHelper.processDurabilityChange(level, stack, amount);
        }
        if (amount <= 0) {
            return;
        }
        stack.setDamageValue(Math.min(stack.getDamageValue() + amount, stack.getMaxDamage()));
    }

    @WrapWithCondition(
            method = "onCraft",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/inventory/Slot;set(Lnet/minecraft/world/item/ItemStack;)V"),
            require = 1)
    private boolean continuum2$keepBrokenTool(Slot slot, ItemStack replacement) {
        return !continuum2$keepsWhenBroken(slot.getItem());
    }
}
