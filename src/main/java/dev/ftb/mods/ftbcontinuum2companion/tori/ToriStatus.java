package dev.ftb.mods.ftbcontinuum2companion.tori;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public enum ToriStatus {
    IDLE(ChatFormatting.GRAY),
    PROCESSING(ChatFormatting.AQUA),
    IN_FLIGHT(ChatFormatting.GOLD),
    COMPLETE(ChatFormatting.GREEN),
    NO_CHIP(ChatFormatting.RED),
    NO_TARGET(ChatFormatting.RED),
    NO_METEOR(ChatFormatting.RED),
    NO_METRONOME(ChatFormatting.RED),
    LOW_CHRONONS(ChatFormatting.RED),
    TIER_TOO_HIGH(ChatFormatting.RED),
    WRONG_ERA(ChatFormatting.RED),
    CLAIMED(ChatFormatting.RED),
    CANCELLED(ChatFormatting.RED);

    private final ChatFormatting colour;

    ToriStatus(ChatFormatting colour) {
        this.colour = colour;
    }

    public boolean busy() {
        return this == PROCESSING || this == IN_FLIGHT;
    }

    public boolean needsAcknowledge() {
        return this == COMPLETE || this == CLAIMED || this == CANCELLED;
    }

    public Component label() {
        return Component.translatable("continuum2.tori.status." + name().toLowerCase(java.util.Locale.ROOT))
                .withStyle(colour);
    }

    public static ToriStatus byOrdinal(int ordinal) {
        ToriStatus[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : IDLE;
    }
}
