package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.oritech;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rearth.oritech.api.item.containers.SimpleInventoryStorage;
import rearth.oritech.block.entity.arcane.EnchantmentCatalystBlockEntity;

@Mixin(value = EnchantmentCatalystBlockEntity.class, remap = false)
public abstract class EnchantmentCatalystLevelCapMixin {
    @Shadow
    @Final
    public SimpleInventoryStorage inventory;

    @Inject(method = "canProceed", at = @At("RETURN"), cancellable = true)
    private void continuum2$capAtDoubleMaxLevel(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) {
            return;
        }
        ItemEnchantments stored = inventory.getItem(0).get(DataComponents.STORED_ENCHANTMENTS);
        if (stored == null || stored.isEmpty()) {
            return;
        }
        Holder<Enchantment> enchantment = stored.keySet().iterator().next();
        int cap = enchantment.value().getMaxLevel() * 2;
        if (inventory.getItem(1).getEnchantments().getLevel(enchantment) >= cap) {
            cir.setReturnValue(false);
        }
    }
}
