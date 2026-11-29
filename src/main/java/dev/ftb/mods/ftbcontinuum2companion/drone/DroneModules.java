package dev.ftb.mods.ftbcontinuum2companion.drone;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class DroneModules {
    private static final String KEY = "DroneModule";

    private DroneModules() {}

    public static void write(ItemStack stack, CompoundTag module) {
        if (module.isEmpty()) {
            return;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(KEY, module.copy()));
    }

    public static CompoundTag read(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag().getCompound(KEY);
    }

    public static String effect(ItemStack stack) {
        return read(stack).getString("Effect");
    }
}
