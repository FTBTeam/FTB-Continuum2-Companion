package dev.ftb.mods.ftbcontinuum2companion.drone;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class BrokenDroneItem extends Item {
    public BrokenDroneItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        DroneModuleItem.describe(stack, tooltip);
        tooltip.add(
                Component.translatable("item.continuum2.broken_drone.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
