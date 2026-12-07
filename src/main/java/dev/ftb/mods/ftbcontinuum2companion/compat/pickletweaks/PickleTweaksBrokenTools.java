package dev.ftb.mods.ftbcontinuum2companion.compat.pickletweaks;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class PickleTweaksBrokenTools {
    private static boolean resolved;
    private static ModConfigSpec.BooleanValue enabled;
    private static MethodHandle validTool;
    private static MethodHandle broken;

    private PickleTweaksBrokenTools() {}

    public static boolean isBroken(ItemStack stack) {
        if (stack.isEmpty() || !resolve()) {
            return false;
        }
        try {
            return enabled.get()
                    && (boolean) validTool.invokeExact(stack.getItem())
                    && (boolean) broken.invokeExact(stack);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isProtectedTool(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem() || !resolve()) {
            return false;
        }
        try {
            return enabled.get() && (boolean) validTool.invokeExact(stack.getItem());
        } catch (Throwable t) {
            return false;
        }
    }

    private static synchronized boolean resolve() {
        if (!resolved) {
            resolved = true;
            if (ModList.get().isLoaded("pickletweaks")) {
                try {
                    MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                    Class<?> configs = Class.forName("com.blakebr0.pickletweaks.config.ModConfigs");
                    Class<?> tweak = Class.forName("com.blakebr0.pickletweaks.tweaks.TweakToolBreaking");
                    enabled = (ModConfigSpec.BooleanValue)
                            configs.getField("ENABLE_TOOL_BREAKING_TWEAK").get(null);
                    validTool =
                            lookup.findStatic(tweak, "isValidTool", MethodType.methodType(boolean.class, Item.class));
                    broken =
                            lookup.findStatic(tweak, "isBroken", MethodType.methodType(boolean.class, ItemStack.class));
                } catch (ReflectiveOperationException | ClassCastException e) {
                    enabled = null;
                }
            }
        }
        return enabled != null && validTool != null && broken != null;
    }
}
