package dev.ftb.mods.ftbcontinuum2companion.drone;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class DroneModuleItem extends Item {
    private final String effect;

    public DroneModuleItem(String effect, Properties properties) {
        super(properties);
        this.effect = effect;
    }

    public String effect() {
        return effect;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.continuum2.drone_module_" + effect + ".tooltip")
                .withStyle(ChatFormatting.GRAY));
    }

    static void describe(ItemStack stack, List<Component> tooltip) {
        String effect = DroneModules.effect(stack);
        if (!effect.isEmpty()) {
            tooltip.add(Component.translatable(
                            "item.continuum2.drone.module",
                            Component.translatable("item.continuum2.drone_module_" + effect))
                    .withStyle(ChatFormatting.AQUA));
        }
    }
}
