package dev.ftb.mods.ftbcontinuum2companion.drone;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class DroneConfig {
    public static ModConfigSpec.DoubleValue SENTINEL_HEALTH;
    public static ModConfigSpec.DoubleValue SENTINEL_ARMOR;
    public static ModConfigSpec.DoubleValue SENTINEL_SPEED;
    public static ModConfigSpec.DoubleValue SENTINEL_DAMAGE;
    public static ModConfigSpec.IntValue SENTINEL_COOLDOWN;
    public static ModConfigSpec.IntValue SENTINEL_FOLLOW_RANGE;
    public static ModConfigSpec.IntValue SENTINEL_BREAK_INTERVAL;
    public static ModConfigSpec.IntValue SENTINEL_BREAK_REACH;
    public static ModConfigSpec.IntValue SENTINEL_WILDERNESS_RADIUS;
    public static ModConfigSpec.IntValue SENTINEL_GUARD_RADIUS;

    public static ModConfigSpec.DoubleValue SABOTEUR_HEALTH;
    public static ModConfigSpec.IntValue SABOTEUR_SEARCH_RANGE;
    public static ModConfigSpec.DoubleValue SABOTEUR_DRAIN_FRACTION;
    public static ModConfigSpec.DoubleValue SABOTEUR_SPEED_MULTIPLIER;
    public static ModConfigSpec.DoubleValue SABOTEUR_SKIP_TICK_CHANCE;
    public static ModConfigSpec.DoubleValue SABOTEUR_HELPER_SPEED_MULTIPLIER;
    public static ModConfigSpec.IntValue SABOTEUR_STEAL_INTERVAL;
    public static ModConfigSpec.IntValue SABOTEUR_MAX_STOLEN_TYPES;
    public static ModConfigSpec.LongValue SABOTEUR_ENERGY_BUFFER;
    public static ModConfigSpec.DoubleValue SABOTEUR_EXTRA_OUTPUT_CHANCE;

    public static ModConfigSpec.DoubleValue PARASITE_HEALTH;
    public static ModConfigSpec.IntValue PARASITE_SEARCH_RANGE;
    public static ModConfigSpec.IntValue PARASITE_INFECT_TICKS;
    public static ModConfigSpec.DoubleValue CORRUPTED_DAMAGE;
    public static ModConfigSpec.IntValue PARASITE_WORK_RADIUS;

    public static ModConfigSpec.IntValue WORK_TICKS;
    public static ModConfigSpec.IntValue IDLE_DESPAWN_TICKS;
    public static ModConfigSpec.DoubleValue PROGRESSION_STEP;

    public static ModConfigSpec.BooleanValue EVENTS_ENABLED;
    public static ModConfigSpec.IntValue EVENT_COOLDOWN_MINUTES;
    public static ModConfigSpec.DoubleValue NATURAL_SPAWN_CHANCE;
    public static ModConfigSpec.IntValue MAX_HOSTILE_PER_PLAYER;

    private DroneConfig() {}

    public static void define(ModConfigSpec.Builder b) {
        b.comment("Sentinel, Saboteur and Parasite drones").push("drones");

        b.push("sentinel");
        SENTINEL_HEALTH = b.defineInRange("health", 30.0, 1.0, 1024.0);
        SENTINEL_ARMOR = b.defineInRange("armor", 6.0, 0.0, 30.0);
        SENTINEL_SPEED = b.defineInRange("flying_speed", 0.6, 0.05, 4.0);
        SENTINEL_DAMAGE = b.defineInRange("attack_damage", 5.0, 0.0, 100.0);
        SENTINEL_COOLDOWN = b.comment("Ticks between tentacle attacks").defineInRange("attack_cooldown", 20, 1, 400);
        SENTINEL_FOLLOW_RANGE = b.defineInRange("follow_range", 32, 4, 128);
        SENTINEL_BREAK_INTERVAL =
                b.comment("Ticks between natural blocks broken").defineInRange("break_interval", 40, 1, 24000);
        SENTINEL_BREAK_REACH = b.defineInRange("break_reach", 4, 1, 16);
        SENTINEL_WILDERNESS_RADIUS = b.comment(
                        "A block is only broken when no block entity and no block outside #continuum2:natural is this close")
                .defineInRange("wilderness_radius", 4, 0, 16);
        SENTINEL_GUARD_RADIUS = b.defineInRange("helper_guard_radius", 24, 4, 64);
        b.pop();

        b.push("saboteur");
        SABOTEUR_HEALTH = b.defineInRange("health", 12.0, 1.0, 1024.0);
        SABOTEUR_SEARCH_RANGE = b.defineInRange("search_range", 48, 4, 128);
        SABOTEUR_DRAIN_FRACTION = b.comment("Share of the machine's maximum input drained each tick")
                .defineInRange("drain_fraction", 0.5, 0.0, 1.0);
        SABOTEUR_SPEED_MULTIPLIER = b.defineInRange("speed_multiplier", 0.5, 0.05, 1.0);
        SABOTEUR_SKIP_TICK_CHANCE = b.comment(
                        "Chance that each update of a machine a hostile Saboteur is attached to is skipped, whatever the Saboteur's job")
                .defineInRange("skip_tick_chance", 0.5, 0.0, 0.95);
        SABOTEUR_HELPER_SPEED_MULTIPLIER = b.defineInRange("helper_speed_multiplier", 2.0, 1.0, 8.0);
        SABOTEUR_STEAL_INTERVAL = b.defineInRange("steal_interval", 100, 1, 24000);
        SABOTEUR_MAX_STOLEN_TYPES = b.defineInRange("max_stolen_types", 8, 1, 27);
        SABOTEUR_ENERGY_BUFFER = b.defineInRange("energy_buffer", 200_000L, 0L, Long.MAX_VALUE / 2);
        SABOTEUR_EXTRA_OUTPUT_CHANCE = b.defineInRange("extra_output_chance", 0.25, 0.0, 1.0);
        b.pop();

        b.push("parasite");
        PARASITE_HEALTH = b.defineInRange("health", 10.0, 1.0, 1024.0);
        PARASITE_SEARCH_RANGE = b.defineInRange("search_range", 32, 4, 128);
        PARASITE_INFECT_TICKS = b.defineInRange("infect_ticks", 100, 1, 24000);
        CORRUPTED_DAMAGE = b.defineInRange("corrupted_attack_damage", 3.0, 0.0, 100.0);
        PARASITE_WORK_RADIUS = b.defineInRange("helper_work_radius", 16, 4, 64);
        b.pop();

        b.push("all");
        WORK_TICKS =
                b.comment("Ticks a helper works before it breaks").defineInRange("work_ticks", 12_000, 1, 1_728_000);
        IDLE_DESPAWN_TICKS = b.comment("Ticks an unattached hostile drone lasts with no player within 128 blocks")
                .defineInRange("idle_despawn_ticks", 6000, 1, 1_728_000);
        PROGRESSION_STEP = b.comment(
                        "How much stronger drone effects get for each incursion reading past the first: hostile health, damage, drain, slowing and infection speed, and helper speed, power and output")
                .defineInRange("progression_step", 0.15, 0.0, 2.0);
        b.pop();

        b.push("spawning");
        EVENTS_ENABLED = b.define("drone_events_enabled", true);
        EVENT_COOLDOWN_MINUTES = b.comment("Shared with the Temporal Patrol's team cooldown")
                .defineInRange("event_cooldown_minutes", 60, 1, 1440);
        NATURAL_SPAWN_CHANCE = b.defineInRange("natural_spawn_chance", 0.02, 0.0, 1.0);
        MAX_HOSTILE_PER_PLAYER = b.defineInRange("max_hostile_per_player", 4, 0, 64);
        b.pop();

        b.pop();
        dev.ftb.mods.ftbcontinuum2companion.robot.Robots.define(b);
        dev.ftb.mods.ftbcontinuum2companion.incursion.variant.VariantConfig.define(b);
        dev.ftb.mods.ftbcontinuum2companion.virus.VirusConfig.define(b);
    }
}
