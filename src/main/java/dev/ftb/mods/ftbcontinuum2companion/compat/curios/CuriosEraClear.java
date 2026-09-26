package dev.ftb.mods.ftbcontinuum2companion.compat.curios;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

public final class CuriosEraClear {
    private CuriosEraClear() {}

    public static void clear(LivingEntity entity) {
        CuriosApi.getCuriosInventory(entity).ifPresent(inventory -> {
            for (ICurioStacksHandler handler : inventory.getCurios().values()) {
                empty(handler.getStacks());
                empty(handler.getCosmeticStacks());
            }
        });
    }

    private static void empty(IDynamicStackHandler stacks) {
        for (int slot = 0; slot < stacks.getSlots(); slot++) {
            stacks.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }
}
