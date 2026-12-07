package dev.ftb.mods.ftbcontinuum2companion.incursion.variant;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class VariantConfig {
    public static ModConfigSpec.BooleanValue ENABLED;
    public static ModConfigSpec.IntValue SWARM_MIN;
    public static ModConfigSpec.IntValue SWARM_MAX;
    public static ModConfigSpec.DoubleValue HEALTH;
    public static ModConfigSpec.DoubleValue DAMAGE;
    public static ModConfigSpec.IntValue FIRE_INTERVAL;
    public static ModConfigSpec.IntValue RIFLE_RANGE;
    public static ModConfigSpec.IntValue ORE_RANGE;
    public static ModConfigSpec.DoubleValue REWARD_CHANCE;
    public static ModConfigSpec.IntValue REWARD_MIN;
    public static ModConfigSpec.IntValue REWARD_MAX;

    private VariantConfig() {}

    public static void define(ModConfigSpec.Builder b) {
        b.comment("Temporal variants: swarms of hostile copies of the player's team that mine ore and shoot")
                .push("temporal_variants");
        ENABLED = b.define("enabled", true);
        SWARM_MIN = b.defineInRange("swarm_min", 8, 1, 64);
        SWARM_MAX = b.defineInRange("swarm_max", 12, 1, 64);
        HEALTH = b.defineInRange("health", 4.0, 1.0, 1024.0);
        DAMAGE = b.comment("Damage of one rifle shot").defineInRange("rifle_damage", 1.5, 0.0, 100.0);
        FIRE_INTERVAL = b.comment("Ticks between rifle shots").defineInRange("fire_interval", 25, 2, 400);
        RIFLE_RANGE = b.defineInRange("rifle_range", 24, 4, 64);
        ORE_RANGE = b.comment("How far a variant looks for ore to mine").defineInRange("ore_range", 32, 4, 64);
        REWARD_CHANCE = b.comment("Chance a variant killed by a player pays Exotic Matter")
                .defineInRange("reward_chance", 0.15, 0.0, 1.0);
        REWARD_MIN = b.defineInRange("reward_min", 1, 0, 10000);
        REWARD_MAX = b.defineInRange("reward_max", 3, 0, 10000);
        b.pop();
    }

    static void applyHealth(TemporalVariant variant) {
        variant.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH.get());
        variant.setHealth(variant.getMaxHealth());
    }
}
