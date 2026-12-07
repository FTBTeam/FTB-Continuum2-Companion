package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.hephaestustools;

import com.titammods.hephaestus_tools.effect.WearCause;
import com.titammods.hephaestus_tools.table.ToolXp;
import com.titammods.hephaestus_tools.tools.item.ModifiableItem;
import com.titammods.hephaestus_tools.tools.nbt.ToolStack;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ModifiableItem.class, remap = false)
public class ModifiableItemUseXpMixin {
    @Inject(method = "damageItem", at = @At("HEAD"))
    private <T extends LivingEntity> void continuum2$useXp(
            ItemStack stack, int amount, T entity, Consumer<Item> onBroken, CallbackInfoReturnable<Integer> cir) {
        if (amount <= 0 || !(entity instanceof ServerPlayer player) || !ToolStack.isInitialized(stack)) {
            return;
        }
        WearCause cause = ToolDurabilityAccessor.continuum2$cause().get();
        if (cause == null || cause == WearCause.USE || cause == WearCause.OTHER) {
            ToolXp.addXp(stack, player, amount);
        }
    }
}
