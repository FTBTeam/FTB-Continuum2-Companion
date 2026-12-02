package dev.ftb.mods.ftbcontinuum2companion.virus;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class VirusConfig {
    public static ModConfigSpec.BooleanValue ENABLED;
    public static ModConfigSpec.IntValue COOLDOWN_MINUTES;
    public static ModConfigSpec.IntValue DURATION_TICKS;
    public static ModConfigSpec.DoubleValue SPEED_MULTIPLIER;
    public static ModConfigSpec.IntValue SPREAD_INTERVAL;
    public static ModConfigSpec.DoubleValue SPREAD_CHANCE;
    public static ModConfigSpec.IntValue SPREAD_RADIUS;
    public static ModConfigSpec.IntValue IMMUNITY_TICKS;
    public static ModConfigSpec.IntValue BURNOUT_IMMUNITY_TICKS;
    public static ModConfigSpec.IntValue SEARCH_RANGE;

    private VirusConfig() {}

    public static void define(ModConfigSpec.Builder b) {
        b.comment("The temporal virus that spreads between machines. Not stopped by /temporalinvasion off or by claims")
                .push("virus");
        ENABLED = b.define("enabled", true);
        COOLDOWN_MINUTES = b.comment("Minutes of a team's play time between two outbreaks")
                .defineInRange("cooldown_minutes", 120, 1, 1440);
        DURATION_TICKS = b.comment("Ticks an infection lasts on a machine before it fades on its own")
                .defineInRange("duration_ticks", 6000, 200, 1_728_000);
        SPEED_MULTIPLIER =
                b.comment("Recipe progress of an infected machine").defineInRange("speed_multiplier", 0.25, 0.0, 1.0);
        SPREAD_INTERVAL = b.comment("Ticks between spread attempts from one infected machine")
                .defineInRange("spread_interval", 1200, 20, 72000);
        SPREAD_CHANCE = b.defineInRange("spread_chance", 0.25, 0.0, 1.0);
        SPREAD_RADIUS = b.defineInRange("spread_radius", 8, 1, 32);
        IMMUNITY_TICKS = b.comment("Ticks a cured or treated machine cannot catch the virus")
                .defineInRange("immunity_ticks", 2400, 0, 1_728_000);
        BURNOUT_IMMUNITY_TICKS = b.comment("Ticks a machine cannot catch the virus again after its infection burns out")
                .defineInRange("burnout_immunity_ticks", 36000, 0, 1_728_000);
        SEARCH_RANGE = b.comment("How far from the player an outbreak looks for its first machine")
                .defineInRange("search_range", 48, 8, 128);
        b.pop();
    }
}
