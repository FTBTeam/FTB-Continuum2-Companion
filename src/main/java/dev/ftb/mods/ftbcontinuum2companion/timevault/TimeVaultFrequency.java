package dev.ftb.mods.ftbcontinuum2companion.timevault;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;

public enum TimeVaultFrequency implements StringRepresentable {
    BLUE(DyeColor.BLUE, ChatFormatting.AQUA),
    GREEN(DyeColor.GREEN, ChatFormatting.GREEN),
    RED(DyeColor.RED, ChatFormatting.RED);

    private final DyeColor dye;
    private final ChatFormatting color;
    private final String serializedName;

    TimeVaultFrequency(DyeColor dye, ChatFormatting color) {
        this.dye = dye;
        this.color = color;
        this.serializedName = name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    public MutableComponent displayName() {
        return Component.translatable("continuum2.time_vault.frequency." + serializedName)
                .withStyle(color);
    }

    @Nullable
    public static TimeVaultFrequency byDye(DyeColor dye) {
        for (TimeVaultFrequency frequency : values()) {
            if (frequency.dye == dye) {
                return frequency;
            }
        }
        return null;
    }

    @Nullable
    public static TimeVaultFrequency byName(String name) {
        for (TimeVaultFrequency frequency : values()) {
            if (frequency.serializedName.equals(name)) {
                return frequency;
            }
        }
        return null;
    }
}
