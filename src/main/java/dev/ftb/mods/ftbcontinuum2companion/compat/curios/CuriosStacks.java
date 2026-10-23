package dev.ftb.mods.ftbcontinuum2companion.compat.curios;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

public final class CuriosStacks {
    private CuriosStacks() {}

    public static List<ItemStack> equipped(LivingEntity entity) {
        List<ItemStack> stacks = new ArrayList<>();
        CuriosApi.getCuriosInventory(entity).ifPresent(inventory -> {
            for (ICurioStacksHandler handler : inventory.getCurios().values()) {
                IDynamicStackHandler slots = handler.getStacks();
                for (int slot = 0; slot < slots.getSlots(); slot++) {
                    ItemStack stack = slots.getStackInSlot(slot);
                    if (!stack.isEmpty()) {
                        stacks.add(stack);
                    }
                }
            }
        });
        return stacks;
    }
}
