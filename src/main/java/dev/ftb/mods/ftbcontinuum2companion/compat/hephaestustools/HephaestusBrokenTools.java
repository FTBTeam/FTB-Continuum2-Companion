package dev.ftb.mods.ftbcontinuum2companion.compat.hephaestustools;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public final class HephaestusBrokenTools {
    private static final String NAMESPACE = "hephaestus_tools";

    private HephaestusBrokenTools() {}

    public static boolean isTool(ItemStack stack) {
        return !stack.isEmpty()
                && stack.isDamageableItem()
                && NAMESPACE.equals(
                        BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    public static boolean isBroken(ItemStack stack) {
        return isTool(stack) && stack.getDamageValue() >= stack.getMaxDamage();
    }
}
