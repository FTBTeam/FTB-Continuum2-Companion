package dev.ftb.mods.ftbcontinuum2companion.timevault;

import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

public class TemporalAnomalyItem extends Item {
    private static final String BARRED = "continuum2_barred";

    public TemporalAnomalyItem(Properties properties) {
        super(properties);
    }

    public static ItemStack forEra(Optional<Era> era) {
        ItemStack stack = new ItemStack(TimeVault.TEMPORAL_ANOMALY.get());
        era.ifPresent(value -> stack.set(
                DataComponents.LORE,
                new ItemLore(List.of(Component.translatable(
                                "continuum2.temporal_anomaly.era",
                                Component.translatable(value.nameKey())
                                        .withStyle(style -> style.withColor(value.color())))
                        .withStyle(ChatFormatting.DARK_GRAY)))));
        return stack;
    }

    public static ItemStack forReason(String reasonKey) {
        ItemStack stack = new ItemStack(TimeVault.TEMPORAL_ANOMALY.get());
        stack.set(
                DataComponents.LORE,
                new ItemLore(List.of(Component.translatable(reasonKey).withStyle(ChatFormatting.DARK_GRAY))));
        CompoundTag marker = new CompoundTag();
        marker.putBoolean(BARRED, true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(marker));
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null && data.copyTag().getBoolean(BARRED)) {
            return;
        }
        tooltip.add(
                Component.translatable("continuum2.temporal_anomaly.tooltip").withStyle(ChatFormatting.DARK_GRAY));
    }
}
