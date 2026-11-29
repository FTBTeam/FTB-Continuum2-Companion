package dev.ftb.mods.ftbcontinuum2companion;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class CompanionConfig {
    public static final ModConfigSpec COMMON_SPEC;
    public static final ModConfigSpec SERVER_SPEC;
    public static final ModConfigSpec CLIENT_SPEC;

    private static final ModConfigSpec.BooleanValue CYBERSPACE_MATRIX_PARTICLES;
    private static final ModConfigSpec.BooleanValue FIREPIT_BUILD_PREVIEW;

    private static final String DEFAULT_UNTAGGED_ITEM_ERA = "future";
    private static final ModConfigSpec.ConfigValue<String> UNTAGGED_ITEM_ERA;
    private static final ModConfigSpec.BooleanValue BLOCK_CONTAINER_ITEMS;
    private static final ModConfigSpec.BooleanValue AE2_ERA_GATE;
    private static final ModConfigSpec.BooleanValue QUEST_REWARD_ERA_GATE;
    private static final ModConfigSpec.BooleanValue MEKANISM_ERA_GATE;
    private static final ModConfigSpec.BooleanValue INTEGRATED_DYNAMICS_ERA_GATE;
    private static final ModConfigSpec.BooleanValue MODULAR_ROUTERS_ERA_GATE;
    private static final ModConfigSpec.BooleanValue FLUX_NETWORKS_ERA_GATE;
    private static final ModConfigSpec.BooleanValue PNEUMATICCRAFT_ERA_GATE;
    private static final ModConfigSpec.BooleanValue ADVANCED_PERIPHERALS_ERA_GATE;
    private static final ModConfigSpec.BooleanValue JUSTDIRETHINGS_ERA_GATE;
    private static final ModConfigSpec.BooleanValue IRREGULAR_IMPLEMENTS_ERA_GATE;
    private static final ModConfigSpec.DoubleValue GOLDEN_CHICKEN_BREED_CHANCE;
    private static final ModConfigSpec.BooleanValue PATROL_ENABLED;
    private static final ModConfigSpec.IntValue PATROL_ROLL_MINUTES;
    private static final ModConfigSpec.DoubleValue PATROL_BASE_CHANCE;
    private static final ModConfigSpec.DoubleValue PATROL_READING_BONUS;
    private static final ModConfigSpec.DoubleValue PATROL_MAX_CHANCE;
    private static final ModConfigSpec.DoubleValue PATROL_TEMPORAL_CHANCE;
    private static final ModConfigSpec.IntValue PATROL_TEMPORAL_WINDOW_MINUTES;
    private static final ModConfigSpec.IntValue PATROL_COOLDOWN_MINUTES;
    private static final ModConfigSpec.IntValue PATROL_END_DISTANCE;
    private static final ModConfigSpec.IntValue PATROL_TIMEOUT_SECONDS;
    private static final ModConfigSpec.IntValue PATROL_SEAL_SECONDS;
    private static final ModConfigSpec.BooleanValue CONTRAPTION_TOOL_STRESS;
    private static final ModConfigSpec.DoubleValue HARVESTER_STRESS_IMPACT;
    private static final ModConfigSpec.BooleanValue BLOCK_TOOLS_ON_CARTS_AND_TRAINS;
    private static final ModConfigSpec.BooleanValue EXCESSIVE_UTILITIES_ERA_GATE;
    private static final ModConfigSpec.BooleanValue RFTOOLS_BUILDER_ERA_GATE;
    private static final ModConfigSpec.BooleanValue NAUTEC_ERA_GATE;
    private static final String DEFAULT_WIRELESS_ENERGY_MIN_ERA = "modern";
    private static final ModConfigSpec.ConfigValue<String> WIRELESS_ENERGY_MIN_ERA;

    private static final ModConfigSpec.BooleanValue CROSS_ERA_TRAVEL_GUARD;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> TRAVEL_EXEMPT_DIMENSION_TYPES;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> TRAVEL_ESCAPE_EXEMPT_DIMENSIONS;
    private static final ModConfigSpec.BooleanValue CREATIVE_BYPASSES_ERA_GUARD;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> BLOCKED_DIMENSIONS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> ANOMALY_HOST_DIMENSIONS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> DIMENSION_VIEW_DISTANCES;

    private static final ModConfigSpec.BooleanValue STUB_CONDITION_DISABLED_FEATURES;
    private static final ModConfigSpec.BooleanValue TOLERATE_CORRUPT_LIGHT_DATA;
    private static final ModConfigSpec.BooleanValue TOLERATE_INVALID_BLOCK_ENTITIES;
    private static final ModConfigSpec.BooleanValue GUARD_OVERSIZED_VEHICLE_BOUNDING_BOX;
    private static final ModConfigSpec.BooleanValue BYPASS_BUCKETLIB_INFINITY_LOOKUP;
    private static final ModConfigSpec.BooleanValue HIDE_JADE_FOR_CHAMPIONS;
    private static final ModConfigSpec.BooleanValue BUDGET_CHUNK_FLUID_SETTLING;
    private static final ModConfigSpec.IntValue CHUNK_FLUID_BUDGET_MILLIS;
    private static final ModConfigSpec.IntValue CHUNK_FLUID_DRAIN_PER_TICK;
    private static final ModConfigSpec.IntValue CHUNK_FLUID_QUEUE_LIMIT;
    private static final ModConfigSpec.IntValue ORE_VEIN_GRID_SIZE;
    private static final ModConfigSpec.IntValue ORE_VEIN_RANDOM_OFFSET;
    private static final ModConfigSpec.IntValue ORE_VEIN_CACHE_SIZE;
    private static final ModConfigSpec.BooleanValue ORE_VEIN_INDICATORS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> ORE_VEIN_EMPTY_WEIGHTS;
    private static final ModConfigSpec.BooleanValue JEI_SHOW_DIMENSION_TIER;
    private static final ModConfigSpec.IntValue SPAWN_CHUNK_RADIUS;
    private static final ModConfigSpec.BooleanValue FIX_SPAWN_PROGRESS_LOG_SPAM;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> TERRAIN_ADAPTATION_EXEMPT_TEMPLATES;
    private static final ModConfigSpec.BooleanValue PREVENT_LOSTCITIES_LIT_CHUNK_WRITES;
    private static final ModConfigSpec.BooleanValue RECALC_LOSTCITIES_SECTION_COUNTS;
    private static final ModConfigSpec.BooleanValue CREATE_LOSTCITIES_BLOCK_ENTITIES;
    private static final ModConfigSpec.BooleanValue DEBUG_LOSTCITIES_LOOT;
    private static final ModConfigSpec.BooleanValue KEEP_LOSTCITIES_QUEUED_STEPS;
    private static final ModConfigSpec.BooleanValue KEEP_LOSTCITIES_ATTACHED_BLOCKS;
    private static final ModConfigSpec.BooleanValue VANILLA_LOSTCITIES_CONNECTIONS;
    private static final ModConfigSpec.DoubleValue PARKED_TRAIN_STATION_CHANCE;
    private static final ModConfigSpec.DoubleValue PARKED_TRAIN_TUNNEL_CHANCE;
    private static final ModConfigSpec.IntValue RAILWAY_CITY_REACH;
    private static final ModConfigSpec.BooleanValue KEEP_MEMORY_CARD_OWNER;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> BIOLITH_OVERWORLD_DIMENSIONS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> DIVISION_RITUAL_DIMENSIONS;

    private static final Predicate<Object> NAMESPACED_ID = o -> o instanceof String s && s.contains(":");
    private static final Predicate<Object> DIMENSION_DISTANCE =
            o -> o instanceof String s && s.matches("[a-z0-9_.-]+:[a-z0-9_./-]+=\\d+");
    private static final Set<String> KNOWN_ERAS = Set.of("prehistoric", "modern", "future");
    private static final Predicate<Object> ERA_ID = o -> o instanceof String s && KNOWN_ERAS.contains(s);
    private static final ModConfigSpec.IntValue FIREPIT_BASE_DURATION;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> TORI_TARGET_ERAS;
    private static final ModConfigSpec.ConfigValue<String> TORI_ENERGY_TIER;
    private static final ModConfigSpec.LongValue TORI_EU_BUFFER;
    private static final ModConfigSpec.IntValue TORI_CHRONON_BUFFER;
    private static final ModConfigSpec.IntValue TORI_LINK_RADIUS;
    private static final ModConfigSpec.IntValue TORI_MAX_RADIUS;
    private static final ModConfigSpec.IntValue TORI_SPAWN_HEIGHT;
    private static final ModConfigSpec.IntValue TORI_FLIGHT_TIMEOUT;
    private static final ModConfigSpec.BooleanValue VARIANTS_ENABLED;
    private static final ModConfigSpec.IntValue VARIANT_LIFETIME;
    private static final ModConfigSpec.IntValue VARIANT_CALL_COOLDOWN;
    private static final ModConfigSpec.IntValue FIREPIT_ADDITIONAL_BLOCK_TIME;
    private static final ModConfigSpec.IntValue BONE_WHISTLE_COOLDOWN;
    private static final ModConfigSpec.BooleanValue LET_PICKUP_MOBS_DESPAWN;
    private static final ModConfigSpec.BooleanValue MOUNTS_FOLLOW_TELEPORTS;

    static {
        ModConfigSpec.Builder common = new ModConfigSpec.Builder();

        common.push("worldgen");
        STUB_CONDITION_DISABLED_FEATURES = common.comment(
                        "Register no-op stubs for configured/placed features that were disabled via neoforge:false conditions, so mod code hard-referencing them cannot crash")
                .define("stub_condition_disabled_features", true);
        TOLERATE_CORRUPT_LIGHT_DATA = common.comment(
                        "Tolerate missing light data sections instead of letting the light engine die and permanently stall chunk generation")
                .define("tolerate_corrupt_light_data", true);
        TOLERATE_INVALID_BLOCK_ENTITIES = common.comment(
                        "Drop a block entity that throws while loading from disk instead of failing the whole chunk. Usually a leftover from a mod that was removed or changed its data format between pack versions")
                .define("tolerate_invalid_block_entities", true);
        SPAWN_CHUNK_RADIUS = common.comment(
                        "Value to force the spawnChunkRadius gamerule to before the level loads, applied on both a dedicated server and a single player world. The pack locks the overworld and sends players to the lobby, so overworld spawn chunks stay loaded for nothing and the first start spends time generating them. 0 skips spawn preparation entirely. Set -1 to leave the gamerule alone")
                .defineInRange("spawn_chunk_radius", 0, -1, 32);
        FIX_SPAWN_PROGRESS_LOG_SPAM = common.comment(
                        "Correct the throttle in vanilla's spawn progress logger. It advances its next-log time by a fixed 500ms per line printed instead of to 500ms from now, so after a quiet stretch it prints one line for every 500ms it fell behind, all at the same instant. Left alone this fills the log with hundreds of identical Preparing spawn area lines")
                .define("fix_spawn_progress_log_spam", true);
        TERRAIN_ADAPTATION_EXEMPT_TEMPLATES = common.comment(
                        "Jigsaw template ids, or prefixes ending in /, whose pieces a structure's terrain adaptation leaves alone. Put the surface pieces of an underground structure here, so encapsulate buries the rest of it without capping the entrance with a lid of terrain")
                .defineListAllowEmpty(
                        "terrain_adaptation_exempt_templates",
                        List.of("ftb:prehistory/cave/entrance/", "ftb:prehistory/cave/tower/"),
                        NAMESPACED_ID);
        common.pop();

        common.push("compat");
        GUARD_OVERSIZED_VEHICLE_BOUNDING_BOX = common.comment(
                        "Substitute a small finite box when a ridden vehicle reports a non-finite or absurdly large bounding box during vehicle movement packets. VanillaBackport's flying Happy Ghast reports AABB.INFINITE, and the collision check that runs on every movement packet then sweeps an unbounded entity query")
                .define("guard_oversized_vehicle_bounding_box", true);
        BYPASS_BUCKETLIB_INFINITY_LOOKUP = common.comment(
                        "Short-circuit BucketLib's infinity-enchantment check, which calls VanillaRegistries.createLookup() on first use and bootstraps the entire vanilla registry set including the multi-noise biome parameter lists. With this pack's biome count that stalls the client for minutes during JEI's recipe rebuild on world join",
                        "Only set this to false if bucketlib-server.toml has infinityEnchantmentEnabled = true, since the bypass reports the enchantment as absent")
                .define("bypass_bucketlib_infinity_lookup", true);
        common.pop();

        common.push("lostcities");
        HIDE_JADE_FOR_CHAMPIONS = common.comment(
                        "Suppress Jade's tooltip while the Champions elite bar is on screen. Both draw top centre and Champions has no config to move or disable its layer, so they overlap on every champion mob. Champions already shows the name, rank and health, which is most of what Jade would say")
                .define("hide_jade_for_champions", true);
        BUDGET_CHUNK_FLUID_SETTLING = common.comment(
                        "Spread the fluid settling a freshly generated chunk owes across later ticks instead of doing all of it inline. A deep ocean chunk marks every water block it places for post-processing, over 10000 of them, and settling that many in one call has been measured at about a second of server tick")
                .define("budget_chunk_fluid_settling", true);
        CHUNK_FLUID_BUDGET_MILLIS = common.comment(
                        "How long one chunk may spend settling fluid inline before the rest is deferred. Wall clock, not a count: individual fluid ticks are not uniform cost, so a count cap does not bound the time")
                .defineInRange("chunk_fluid_budget_millis", 15, 1, 1000);
        CHUNK_FLUID_DRAIN_PER_TICK = common.comment("How many deferred fluid positions are settled per server tick")
                .defineInRange("chunk_fluid_drain_per_tick", 512, 16, 20000);
        CHUNK_FLUID_QUEUE_LIMIT = common.comment(
                        "Maximum deferred fluid positions held at once. Past this the budget is ignored and fluid settles inline again, so generation stalls instead of the backlog growing without bound. A deferred position whose chunk unloads is retried rather than discarded, and the whole queue is cleared when the server stops")
                .defineInRange("chunk_fluid_queue_limit", 200000, 1000, 5000000);
        PREVENT_LOSTCITIES_LIT_CHUNK_WRITES = common.comment(
                        "Prevent Lost Cities from writing blocks into already-lit neighbor chunks (border vines and cross-chunk shape updates), the root cause of its light corruption")
                .define("prevent_lit_chunk_writes", true);
        RECALC_LOSTCITIES_SECTION_COUNTS = common.comment(
                        "Recalculate LevelChunkSection block counters after Lost Cities finishes writing a chunk. Its SectionCache writes sections from worldgen threads via setBlockState(.., false), and the nonEmptyBlockCount short is mutated outside that lock, so concurrent writes lose increments. A section whose counter reaches 0 reports air for every block it holds: invisible, no collision, no interaction, until a relog reloads it from disk and recalculates")
                .define("recalc_section_counts", true);
        CREATE_LOSTCITIES_BLOCK_ENTITIES = common.comment(
                        "Give every block Lost Cities places that needs a block entity one, so beds, banners, signs, skulls and plain chests render")
                .define("create_missing_block_entities", true);
        DEBUG_LOSTCITIES_LOOT = common.comment(
                        "Log where Lost Cities sets chest loot and anything that later removes or replaces a chest block entity holding a loot table")
                .define("debug_loot", false);
        KEEP_LOSTCITIES_QUEUED_STEPS = common.comment(
                        "Run the steps Lost Cities queues while generating a chunk (chest loot, saplings, spawners) on the same building data they were queued on. Without it, a chunk whose building data Lost Cities does not cache loses them all")
                .define("keep_queued_steps", true);
        KEEP_LOSTCITIES_ATTACHED_BLOCKS = common.comment(
                        "Keep signs, buttons, levers and other wall-attached blocks that Lost Cities places before the block they hang on. It updates a block's neighbours before writing the block itself, so a wall sign placed earlier in a part sees air behind it and breaks, which removed every wall sign facing north or west in a part's own frame. Ladders were already exempt in Lost Cities itself")
                .define("keep_attached_blocks", true);
        VANILLA_LOSTCITIES_CONNECTIONS = common.comment(
                        "Connect fences, bars, panes and walls that Lost Cities places the way vanilla does: to full blocks and to other fences, walls and gates. Lost Cities' own rule connects them to anything that is not air or leaves, so they reached into ferns, bottom slabs, signs and chests")
                .define("vanilla_connections", true);
        PARKED_TRAIN_STATION_CHANCE = common.comment(
                        "Chance that an underground Lost Cities station chunk gets a parked Create train on one of its tracks, from the templates in data/<namespace>/structure/parked_train/. The train is glued but not assembled: a player places a Train Station and assembles it. 0 turns parked trains off at stations")
                .defineInRange("parked_train_station_chance", 0.06, 0.0, 1.0);
        PARKED_TRAIN_TUNNEL_CHANCE = common.comment(
                        "Chance that a straight Lost Cities railway tunnel chunk gets a parked Create train. 0 turns them off in tunnels")
                .defineInRange("parked_train_tunnel_chance", 0.004, 0.0, 1.0);
        RAILWAY_CITY_REACH = common.comment(
                        "With railwaysCanEnd on, Lost Cities lays a railway node only when a city is one railway spacing away, so two cities further apart, or across a sea, never get a line between them. A node also gets its line when there is a city within this many railway spacings on both sides of it, so lines run between cities up to twice this far apart and still end one node past the last city. 0 keeps Lost Cities' own rule")
                .defineInRange("railway_city_reach", 6, 0, 32);
        common.pop();

        common.push("ore_veins");
        ORE_VEIN_GRID_SIZE = common.comment(
                        "Ore veins are placed on a grid this many chunks wide; one vein per grid cell at most")
                .defineInRange("grid_size", 3, 1, 16);
        ORE_VEIN_RANDOM_OFFSET = common.comment(
                        "Maximum random offset in blocks of a vein centre from its grid cell centre")
                .defineInRange("random_offset", 16, 0, 64);
        ORE_VEIN_CACHE_SIZE = common.comment(
                        "Generated veins kept in memory while their chunks are still being generated")
                .defineInRange("cache_size", 256, 16, 4096);
        ORE_VEIN_INDICATORS = common.comment("Place surface indicator blocks above veins that define them")
                .define("indicators", true);
        ORE_VEIN_EMPTY_WEIGHTS = common.comment(
                        "Per-dimension weight of placing no vein in a grid cell, as dimension=weight. It rolls against the summed weight of the veins eligible in that cell, so a dimension whose veins total 100 with an empty weight of 200 fills a third of its cells",
                        "A dimension not listed fills every cell that has an eligible vein")
                .defineListAllowEmpty("empty_cell_weights", List.of(), DIMENSION_DISTANCE);
        common.pop();

        common.push("jei");
        JEI_SHOW_DIMENSION_TIER = common.comment(
                        "Draw the dimension tier (T1, T2, ...) on the dimension icons of the Ore Vein Diagram")
                .define("show_dimension_tier", true);
        common.pop();

        common.push("advancedperipherals");
        KEEP_MEMORY_CARD_OWNER = common.comment(
                        "Leave the owner on an Advanced Peripherals memory card when it is inserted into "
                                + "an Inventory Manager, so one card can bind more than one manager")
                .define("keep_memory_card_owner", true);
        common.pop();

        common.push("excessive_utilities");
        DIVISION_RITUAL_DIMENSIONS = common.comment(
                        "Dimensions where the Division Sigil activation ritual is allowed. The mod normally requires a biome tagged #c:is_overworld, which none of our era dimensions carry and which we cannot grant them without also letting Mekanism and Actually Additions ores generate there")
                .defineListAllowEmpty(
                        "division_ritual_dimensions", List.of("ftb:prehistoric", "ftb:modern"), NAMESPACED_ID);
        common.pop();

        common.push("biolith");
        BIOLITH_OVERWORLD_DIMENSIONS = common.comment(
                        "Dimensions whose biome sources are registered with Biolith as overworld-type so its biome injections (e.g. Quark cave biomes) apply there")
                .defineListAllowEmpty("overworld_type_dimensions", List.of("ftb:prehistoric"), NAMESPACED_ID);
        common.pop();

        common.push("firepit");
        FIREPIT_BASE_DURATION = common.comment(
                        "Base firepit processing duration for one occupied input block, in ticks")
                .defineInRange("base_duration", 1200, 1, Integer.MAX_VALUE);
        FIREPIT_ADDITIONAL_BLOCK_TIME = common.comment(
                        "Additional firepit processing time for each occupied input block after the first, in ticks")
                .defineInRange("additional_block_time", 100, 0, Integer.MAX_VALUE);
        common.pop();

        common.push("mobs");
        LET_PICKUP_MOBS_DESPAWN = common.comment(
                        "Let a mob that picks up an item still despawn. Vanilla makes it persistent the moment it picks anything up, so zombies holding dropped tools and armour pile up around bases and farms and are never cleared",
                        "When such a mob despawns, the items it picked up are dropped where it stood, so nothing a player lost is deleted. Gear it spawned with is not dropped. A mob with a custom name stays persistent, and so does one that was already persistent before the pickup")
                .define("let_pickup_mobs_despawn", true);
        MOUNTS_FOLLOW_TELEPORTS = common.comment(
                        "Bring a ridden animal along when its rider teleports within the same dimension, and put the rider back on it. Covers /home, /back, /warp, /spawn and /tp. Without it vanilla dismounts the rider and leaves the mount behind",
                        "Teleports to another dimension still leave the mount where it was, so a Prehistoric animal cannot be carried into another era. A mount that would not fit at the destination is also left behind")
                .define("mounts_follow_teleports", true);
        common.pop();

        dev.ftb.mods.ftbcontinuum2companion.drone.DroneConfig.define(common);
        COMMON_SPEC = common.build();

        ModConfigSpec.Builder server = new ModConfigSpec.Builder();
        server.push("time_vault");
        UNTAGGED_ITEM_ERA = server.comment(
                        "Origin era recorded for items carrying no #ftb:era/* tag. An item is reachable from its origin era and every era after it, so future means an untagged item is reachable from the Future era only",
                        "future is the correct default because it is safe and cheap to author: the tagging job becomes the small prehistoric and modern allowlists, and anything you forget to tag stays locked to the Future rather than leaking backwards and breaking progression",
                        "Setting this to prehistoric inverts that - every untagged item becomes reachable from every era, which effectively disables gating until the whole registry is tagged",
                        "This is a SERVER config so it syncs to clients; the client resolves eras locally to predict slot placement and a per-side difference would show as flicker")
                .define("untagged_item_era", DEFAULT_UNTAGGED_ITEM_ERA, ERA_ID);
        BLOCK_CONTAINER_ITEMS = server.comment(
                        "Refuse any item that can hold other items - backpacks, bundles, shulker boxes, storage cells, filled block containers, and anything carrying a captured mob - everywhere the era model is enforced: Time Vault insertion and the per-item AE2 gate",
                        "Without this an item's own era tag decides whether it may move, so a container tagged for an early era carries whatever is inside it past the gate, which is the one way to reach later-era items in an earlier era",
                        "Detection is by capability and contents, not by name: an item is a container if it hands out an item handler, is a shulker box, or carries items or a saved entity in its components. Anything that slips through goes in the #ftb:vault_forbidden item tag, which applies whatever this is set to")
                .define("block_container_items", true);
        AE2_ERA_GATE = server.comment(
                        "Apply the Time Vault era model to AE2 ME networks. In an earlier era, later-era items reachable through a cross-dimensional network (quantum bridge, wireless terminal) show as aggregated Temporal Anomaly entries in terminals and refuse insertion and extraction",
                        "The check is on the era of whoever or whatever performs the insert or extract, not on where the item ends up: it does not follow an item to a storage bus, P2P tunnel or pattern provider sitting in another era. Item P2P tunnels and pattern-provider pushes bypass the check entirely, since neither goes through NetworkStorage. The quantum ring and quantum link are Modern items, so a bridge between a Modern base and a Future base is the usual way to reach this")
                .define("ae2_era_gate", true);
        QUEST_REWARD_ERA_GATE = server.comment(
                        "Refuse later-era quest item rewards through FTB Quests claim events, leaving them unclaimed until claimed in a suitable era. Rewards are no longer parked in the Time Vault",
                        "Table rewards are checked before rolling: a table containing a later-era item waits until all its items are allowed, because FTB Quests 2101.1.37 does not propagate child claim failures",
                        "Loot crates are checked the same way before they open, by hand on both client and server, and in a Loot Crate Opener, which uses its own era even when its owner is offline")
                .define("quest_reward_era_gate", true);
        MEKANISM_ERA_GATE = server.comment(
                        "Confine a Quantum Entangloporter frequency to a single era. The frequency is one shared buffer for items, fluids, chemicals, energy and heat, with no record of which machine contributed what, so there is no way to filter it per item the way the AE2 gate does",
                        "While active Entangloporters on a frequency sit in more than one era, every Entangloporter on it reports no frequency: all five capability holders hand out empty lists and the auto-eject is skipped, so nothing moves in either direction. Bring them back into one era and the frequency works again",
                        "Dimensions that no era claims count as their own era, so a frequency reaching into an unclassified dimension also stops")
                .define("mekanism_era_gate", true);
        INTEGRATED_DYNAMICS_ERA_GATE = server.comment(
                        "Confine an Integrated Dynamics omnidirectional connector group to a single era. Two connectors sharing a group id join their networks whatever dimension they are in, and with Integrated Tunnels that is unrestricted item, fluid and energy movement between them",
                        "With this on, a connector is refused entry to a group that already has a member in another era, so the networks never merge and nothing can be moved between them. Same-era groups over any distance are untouched",
                        "The monodirectional connectors are same-dimension by design and are not affected. Integrated Terminals and Integrated Tunnels need no gate of their own: they can only reach what the network already joined")
                .define("integrated_dynamics_era_gate", true);
        MODULAR_ROUTERS_ERA_GATE = server.comment(
                        "Confine Modular Routers to a single era. A Sender Mk3 pushes items to any bound inventory in any dimension and the Player Module reaches the router owner's inventory wherever they are",
                        "The target check the mod already runs for every targeted module refuses a target in another era, and the Player Module reuses the mod's own dimension-blacklist path, so a router in one era simply finds nothing to act on in another. Mekanistic Routers rides on the same modules and needs no gate of its own",
                        "The mod's own dimension blacklist is a fixed list of dimensions and cannot express \"same era\", which is why this is a gate rather than a config entry")
                .define("modular_routers_era_gate", true);
        FLUX_NETWORKS_ERA_GATE = server.comment(
                        "Hold Flux networks to the wireless-energy era rule below. Flux plugs and points join a per-player wireless energy network that spans dimensions",
                        "A device is refused entry to a network holding a device the rule will not let it reach. Same-era networks over any distance are always fine")
                .define("flux_networks_era_gate", true);
        PNEUMATICCRAFT_ERA_GATE = server.comment(
                        "Stop a PneumaticCraft Aerial Interface reaching a player in another era. It pipes items, XP and pressure into the bound player's inventory wherever that player is",
                        "This reuses the mod's own dimension-blacklist path, so the interface reports the same disconnected state it would for a blacklisted dimension and reconnects when the player returns to its era")
                .define("pneumaticcraft_era_gate", true);
        ADVANCED_PERIPHERALS_ERA_GATE = server.comment(
                        "Stop an Advanced Peripherals Inventory Manager reaching a player in another era. It resolves its owner from the server-wide player list, so it reaches them in any dimension",
                        "The manager reports no owner across eras, which is the same state it is in when no owner is bound, so the peripheral's existing handling covers it. The block keeps working normally for a player in its own era")
                .define("advanced_peripherals_era_gate", true);
        JUSTDIRETHINGS_ERA_GATE = server.comment(
                        "Stop a JustDireThings Player Accessor reading or writing a player's inventory across eras. This reuses the mod's own dimension-validity check, so the accessor invalidates exactly as it does for a blacklisted dimension",
                        "Also holds a Block Swapper linked to a partner in another era to forward-only swaps: a block may go to the later era only where the later era's side is air, so nothing comes back in time, and no entity is swapped across eras. Moving the budding time crystal forward to the Future Hub still works",
                        "The mod's own player_accessor_blacklisted_dimensions list is a fixed set of dimensions and cannot express \"same era\", which is why this is a gate rather than a config entry")
                .define("justdirethings_era_gate", true);
        IRREGULAR_IMPLEMENTS_ERA_GATE = server.comment(
                        "Hold Irregular Implements spectre coils to the wireless-energy era rule below. A coil draws from a per-player spectre energy store that every coil that player owns shares, whatever dimension it sits in",
                        "A coil in an era before the floor exposes no energy handler at all, so it neither draws nor fills. Coils at or after the floor share freely, which is the point of the carve-out")
                .define("irregular_implements_era_gate", true);
        GOLDEN_CHICKEN_BREED_CHANCE = server.comment(
                        "Chance that two Irregular Implements Golden Chickens breed another Golden Chicken. Any other result is an ordinary chicken",
                        "The mod always breeds a Golden Chicken, so one Golden Egg grew into a gold farm fed on seeds. 1.0 restores that")
                .defineInRange("golden_chicken_breed_chance", 0.05, 0.0, 1.0);
        EXCESSIVE_UTILITIES_ERA_GATE = server.comment(
                        "Hold Excessive Utilities wireless FE batteries to the wireless-energy era rule below. They join a per-player network that spans dimensions",
                        "A battery in an era before the floor is refused entry to the network. Batteries at or after the floor share freely")
                .define("excessive_utilities_era_gate", true);
        RFTOOLS_BUILDER_ERA_GATE = server.comment(
                        "Stop an RFTools Builder acting on a Space Chamber in another era. A chamber channel records the dimension it was created in, and the Builder resolves that dimension remotely, so it can copy or move a whole region including its inventories across eras",
                        "Across eras the Builder resolves no target level, which is the same state it is in when the chamber's dimension is unloaded, so it simply does nothing that tick")
                .define("rftools_builder_era_gate", true);
        NAUTEC_ERA_GATE = server.comment(
                        "Apply the era model to NauTec's two cross-dimensional systems. A Resonance network pools AP and FE from Uplink Arrays, Resonance Nodes, Extradimensional Energy Storage and Resonance Charms in every dimension, and Resonant Storage, Vaults and Cisterns share one item or fluid store per channel wherever they are placed",
                        "The Resonance network is held to the wireless-energy era rule below: each tick it runs once per era it may reach, so a node or charm only trades with uplinks and batteries it is allowed to, and shows No core when every uplink is out of reach",
                        "Resonant storage gets the hard single-era rule: each era keeps its own store for every channel, so the same channel opens a different inventory in each era and nothing placed in one era can be taken out in another. Dimensions that no era claims share one store of their own")
                .define("nautec_era_gate", true);
        WIRELESS_ENERGY_MIN_ERA = server.comment(
                        "Earliest era in which a wireless energy link may cross an era boundary. Energy is not items: a beamed-in supply skews the pace of an era rather than handing a player tech they should not have, so it does not need the hard single-era rule the item networks get",
                        "modern means energy flows freely between Modern and Future in both directions, and never reaches Prehistoric. That keeps the Prehistoric era genuinely primitive, which is the one place a free power supply would break the intended experience",
                        "Set this to prehistoric to allow wireless energy everywhere, or to future to confine every cross-era link to the Future",
                        "A dimension no era claims is never reachable by a cross-era link regardless of this setting")
                .define("wireless_energy_min_era", DEFAULT_WIRELESS_ENERGY_MIN_ERA, ERA_ID);
        server.pop();

        server.push("travel");
        CROSS_ERA_TRAVEL_GUARD = server.comment(
                        "Cancel any entity transition between two dimensions that belong to different eras. Every cross-dimensional move of a player or entity in 1.21.1 runs through Entity.changeDimension, so this one check covers teleporters, portal guns, dislocators, hearthstones and /tp alike",
                        "A dimension that no era claims counts as its own era, so travel into an unclassified dimension is refused rather than quietly allowed",
                        "NeoSync shell travel is the sanctioned way across eras and is exempted by a one-shot grant the pack scripts issue when a sync starts")
                .define("cross_era_guard", true);
        TRAVEL_EXEMPT_DIMENSION_TYPES = server.comment(
                        "Dimension types that the cross-era guard ignores on either side of a transition. Use this for interior spaces that belong to whatever era their entrance sits in rather than to an era of their own",
                        "dwm:tardis covers Doctor Who TARDIS interiors: the interior travels with its shell, so entering one is never era travel. Restricting where a TARDIS may land is a separate Phase 5 job")
                .defineListAllowEmpty("exempt_dimension_types", List.of("dwm:tardis"), NAMESPACED_ID);
        TRAVEL_ESCAPE_EXEMPT_DIMENSIONS = server.comment(
                        "Dimensions that may always be LEFT without an era check. Travel into them is still governed by the era rules",
                        "The vanilla overworld is the staging dimension: new players are placed there for an instant before FTB Team Bases moves them to the lobby, and the overworld lock ejects anyone found there. Both of those rescue teleports are cross-era by definition and must never be refused, or a new player is stranded at world spawn with every exit blocked")
                .defineListAllowEmpty("escape_exempt_dimensions", List.of("minecraft:overworld"), NAMESPACED_ID);
        CREATIVE_BYPASSES_ERA_GUARD = server.comment(
                        "Let a player in creative or spectator mode cross era boundaries freely, so /tpx and the other admin teleports keep working",
                        "Creative and spectator already sit outside the progression rules the era model exists to protect, and being unable to reach another era is the difference between usable and useless for building, testing and moderation",
                        "This only covers the player who is in creative or spectator. Entities they are riding or that are following them are still governed by the era rules")
                .define("creative_bypasses_era_guard", true);
        BLOCKED_DIMENSIONS = server.comment(
                        "Dimensions no entity may ever travel into, whatever the era rules, game mode or other exemptions say",
                        "nuclearcraft:wasteland is cut from the pack: its portal recipes are disabled, and this stops any other way in, from a generated portal to a teleporter or /tp")
                .defineListAllowEmpty("blocked_dimensions", List.of("nuclearcraft:wasteland"), NAMESPACED_ID);
        server.pop();

        server.push("anomalies");
        ANOMALY_HOST_DIMENSIONS = server.comment(
                        "Dimensions where NuclearCraft spawns its anomalies, in addition to its own Wasteland dimension",
                        "Outside the Wasteland dimension an anomaly only spawns where the surface biome is nuclearcraft:wasteland, so these dimensions get anomalies inside their wasteland regions and nowhere else")
                .defineListAllowEmpty("anomaly_host_dimensions", List.of("ftb:modern"), NAMESPACED_ID);
        server.pop();

        server.push("view_distance");
        DIMENSION_VIEW_DISTANCES = server.comment(
                        "Per-dimension view distance in chunks, as dimension=distance. Every dimension not listed keeps the server's view-distance from server.properties",
                        "The lobby is a void dimension around one structure, so a long view distance there costs almost nothing and lets new players see the whole build",
                        "A player still sees no further than their own Render Distance setting. Values are clamped to the 2 to 32 range vanilla allows")
                .defineListAllowEmpty("dimensions", List.of("ftbteambases:lobby=32"), DIMENSION_DISTANCE);
        server.pop();

        server.push("tori");
        TORI_TARGET_ERAS = server.comment("Eras a Meteor Targeting Chip may mark and a TORI may strike")
                .defineListAllowEmpty("target_eras", List.of("prehistoric", "modern"), ERA_ID);
        TORI_ENERGY_TIER = server.comment(
                        "Highest Modern Industrialization cable tier the TORI accepts. A meteor recipe above it is refused")
                .define("energy_tier", "ev");
        TORI_EU_BUFFER =
                server.comment("EU the TORI can hold").defineInRange("eu_buffer", 4_000_000L, 1L, Long.MAX_VALUE);
        TORI_CHRONON_BUFFER =
                server.comment("Chronons the TORI can hold").defineInRange("chronon_buffer", 2000, 1, 65535);
        TORI_LINK_RADIUS = server.comment("How far the TORI looks for a Tempad metronome, in blocks on each axis")
                .defineInRange("metronome_radius", 8, 1, 32);
        TORI_MAX_RADIUS = server.comment(
                        "Radius checked for claims when a chip marks a target, so a meteor of any size stays outside other teams' land")
                .defineInRange("max_meteor_radius", 6, 1, 16);
        TORI_SPAWN_HEIGHT = server.comment("How far above the target a meteor enters the world, in blocks")
                .defineInRange("spawn_height", 96, 16, 256);
        TORI_FLIGHT_TIMEOUT = server.comment("Ticks a meteor may fly before it is treated as landed on its target")
                .defineInRange("flight_timeout", 600, 100, 6000);
        server.pop();

        server.push("variants");
        VARIANTS_ENABLED = server.comment(
                        "Let players open a Multidimensional Call with /multidimcall, which summons a hologram variant of themselves that opens one of the variant shops defined under data/<namespace>/continuum2/variant/",
                        "Calls only work in the Future and cost the chronons named in the variant's file, drawn from Chronon Cells or Batteries the player carries")
                .define("enabled", true);
        VARIANT_LIFETIME = server.comment("Seconds a summoned variant stays before it vanishes and closes its shop")
                .defineInRange("lifetime_seconds", 180, 10, 3600);
        VARIANT_CALL_COOLDOWN = server.comment(
                        "Seconds a player must wait after a call before making another. The chronon cost is the main limit, so this defaults to none")
                .defineInRange("call_cooldown_seconds", 0, 0, 86400);
        server.pop();

        server.push("create");
        CONTRAPTION_TOOL_STRESS = server.comment(
                        "Charge a Create contraption's mover for the tools it carries. Create charges a bearing, piston, pulley or gantry shaft a flat stress whatever is mounted on it, so a contraption full of drills cost the same as an empty one",
                        "With this on, every tool on the contraption adds its own stress impact from Create's config to the block moving it, per RPM of that block")
                .define("contraption_tool_stress", true);
        HARVESTER_STRESS_IMPACT = server.comment(
                        "Stress impact per RPM a Mechanical Harvester adds to the block moving its contraption. Create gives the harvester no stress value of its own because it only works on a contraption")
                .defineInRange("harvester_stress_impact", 8.0, 0.0, 4096.0);
        BLOCK_TOOLS_ON_CARTS_AND_TRAINS = server.comment(
                        "Stop Mechanical Drills, Saws and Harvesters working on minecart and train contraptions. Those contraptions take no rotation, so there is no stress to charge them and the tools would work for nothing",
                        "Ploughs, rollers, deployers and storage on carts and trains are left alone")
                .define("block_tools_on_carts_and_trains", true);
        server.pop();

        server.push("bone_whistle");
        BONE_WHISTLE_COOLDOWN = server.comment("Cooldown after using the Bone Whistle, in ticks")
                .defineInRange("cooldown", 40, 0, 6000);
        server.pop();

        server.push("temporal_patrol");
        PATROL_ENABLED = server.comment(
                        "Temporal Patrol incursions. Off stops every roll; /temporalpatrol start still works")
                .define("enabled", true);
        PATROL_ROLL_MINUTES = server.comment("Minutes of a player's play time between two rolls for a patrol")
                .defineInRange("roll_minutes", 5, 1, 120);
        PATROL_BASE_CHANCE = server.comment("Chance a roll starts a patrol at the first incursion reading")
                .defineInRange("base_chance", 0.10, 0.0, 1.0);
        PATROL_READING_BONUS = server.comment(
                        "Extra share of the base chance for each incursion reading after the first, so incursions come more often as the readings climb")
                .defineInRange("reading_bonus", 0.15, 0.0, 5.0);
        PATROL_MAX_CHANCE =
                server.comment("Ceiling on the reading-scaled chance").defineInRange("max_chance", 0.25, 0.0, 1.0);
        PATROL_TEMPORAL_CHANCE = server.comment(
                        "Chance a roll starts a patrol when the player opened a Time Vault or synced to another era within the window below")
                .defineInRange("temporal_action_chance", 0.50, 0.0, 1.0);
        PATROL_TEMPORAL_WINDOW_MINUTES = server.comment(
                        "How long a temporal action keeps the higher chance, in minutes")
                .defineInRange("temporal_action_window_minutes", 10, 0, 120);
        PATROL_COOLDOWN_MINUTES = server.comment(
                        "Minutes of team play time between the end of one patrol and the next roll that can start one")
                .defineInRange("cooldown_minutes", 60, 0, 1440);
        PATROL_END_DISTANCE = server.comment(
                        "A patrol ends with no reward when its target goes this many blocks from the door")
                .defineInRange("end_distance", 64, 16, 256);
        PATROL_TIMEOUT_SECONDS = server.comment("A patrol still running after this many seconds ends with no reward")
                .defineInRange("timeout_seconds", 300, 30, 3600);
        PATROL_SEAL_SECONDS = server.comment("How long a Peaceful patrol door stays open waiting to be sealed")
                .defineInRange("seal_seconds", 30, 5, 600);
        server.pop();

        SERVER_SPEC = server.build();

        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        client.push("cyberspace");
        CYBERSPACE_MATRIX_PARTICLES = client.comment("Show the floating numbers in the private Cyberspace")
                .define("matrix_particles", true);
        client.pop();
        client.push("firepit");
        FIREPIT_BUILD_PREVIEW = client.comment(
                        "Show ghost blocks where an unlit Firepit still needs hull, floor and chamber blocks")
                .define("build_preview", true);
        client.pop();
        CLIENT_SPEC = client.build();
    }

    private CompanionConfig() {}

    public static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, COMMON_SPEC);
        container.registerConfig(ModConfig.Type.SERVER, SERVER_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
    }

    private static boolean enabledOrUnloaded(ModConfigSpec spec, ModConfigSpec.BooleanValue value) {
        return !spec.isLoaded() || value.get();
    }

    private static String stringOrDefault(
            ModConfigSpec spec, ModConfigSpec.ConfigValue<String> value, String fallback) {
        return spec.isLoaded() ? value.get() : fallback;
    }

    private static List<? extends String> listOrEmpty(
            ModConfigSpec spec, ModConfigSpec.ConfigValue<List<? extends String>> value) {
        return spec.isLoaded() ? value.get() : List.of();
    }

    private static <T> T serverValue(ModConfigSpec.ConfigValue<T> value) {
        return SERVER_SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static List<? extends String> toriTargetEras() {
        return serverValue(TORI_TARGET_ERAS);
    }

    public static String toriEnergyTier() {
        return serverValue(TORI_ENERGY_TIER);
    }

    public static long toriEuBuffer() {
        return serverValue(TORI_EU_BUFFER);
    }

    public static int toriChrononBuffer() {
        return serverValue(TORI_CHRONON_BUFFER);
    }

    public static int toriLinkRadius() {
        return serverValue(TORI_LINK_RADIUS);
    }

    public static int toriMaxRadius() {
        return serverValue(TORI_MAX_RADIUS);
    }

    public static int toriSpawnHeight() {
        return serverValue(TORI_SPAWN_HEIGHT);
    }

    public static int toriFlightTimeoutTicks() {
        return serverValue(TORI_FLIGHT_TIMEOUT);
    }

    public static boolean variantsEnabled() {
        return serverValue(VARIANTS_ENABLED);
    }

    public static int variantLifetimeTicks() {
        return serverValue(VARIANT_LIFETIME) * 20;
    }

    public static int variantCallCooldownTicks() {
        return serverValue(VARIANT_CALL_COOLDOWN) * 20;
    }

    public static boolean stubConditionDisabledFeatures() {
        return enabledOrUnloaded(COMMON_SPEC, STUB_CONDITION_DISABLED_FEATURES);
    }

    public static boolean tolerateCorruptLightData() {
        return enabledOrUnloaded(COMMON_SPEC, TOLERATE_CORRUPT_LIGHT_DATA);
    }

    public static boolean tolerateInvalidBlockEntities() {
        return enabledOrUnloaded(COMMON_SPEC, TOLERATE_INVALID_BLOCK_ENTITIES);
    }

    public static boolean guardOversizedVehicleBoundingBox() {
        return enabledOrUnloaded(COMMON_SPEC, GUARD_OVERSIZED_VEHICLE_BOUNDING_BOX);
    }

    public static boolean bypassBucketLibInfinityLookup() {
        return enabledOrUnloaded(COMMON_SPEC, BYPASS_BUCKETLIB_INFINITY_LOOKUP);
    }

    public static boolean hideJadeForChampions() {
        return enabledOrUnloaded(COMMON_SPEC, HIDE_JADE_FOR_CHAMPIONS);
    }

    public static boolean budgetChunkFluidSettling() {
        return enabledOrUnloaded(COMMON_SPEC, BUDGET_CHUNK_FLUID_SETTLING);
    }

    public static int chunkFluidBudgetMillis() {
        return COMMON_SPEC.isLoaded() ? CHUNK_FLUID_BUDGET_MILLIS.get() : 15;
    }

    public static int chunkFluidDrainPerTick() {
        return COMMON_SPEC.isLoaded() ? CHUNK_FLUID_DRAIN_PER_TICK.get() : 512;
    }

    public static int oreVeinGridSize() {
        return COMMON_SPEC.isLoaded() ? ORE_VEIN_GRID_SIZE.get() : 3;
    }

    public static int oreVeinRandomOffset() {
        return COMMON_SPEC.isLoaded() ? ORE_VEIN_RANDOM_OFFSET.get() : 16;
    }

    public static int oreVeinCacheSize() {
        return COMMON_SPEC.isLoaded() ? ORE_VEIN_CACHE_SIZE.get() : 256;
    }

    public static int oreVeinEmptyWeight(ResourceKey<Level> dimension) {
        if (!COMMON_SPEC.isLoaded()) {
            return 0;
        }
        String prefix = dimension.location() + "=";
        for (String entry : ORE_VEIN_EMPTY_WEIGHTS.get()) {
            if (entry.startsWith(prefix)) {
                return Integer.parseInt(entry.substring(prefix.length()));
            }
        }
        return 0;
    }

    public static boolean cyberspaceMatrixParticles() {
        return enabledOrUnloaded(CLIENT_SPEC, CYBERSPACE_MATRIX_PARTICLES);
    }

    public static boolean firepitBuildPreview() {
        return enabledOrUnloaded(CLIENT_SPEC, FIREPIT_BUILD_PREVIEW);
    }

    public static boolean oreVeinIndicators() {
        return enabledOrUnloaded(COMMON_SPEC, ORE_VEIN_INDICATORS);
    }

    public static boolean jeiShowDimensionTier() {
        return enabledOrUnloaded(COMMON_SPEC, JEI_SHOW_DIMENSION_TIER);
    }

    public static int chunkFluidQueueLimit() {
        return COMMON_SPEC.isLoaded() ? CHUNK_FLUID_QUEUE_LIMIT.get() : 200_000;
    }

    public static int spawnChunkRadius() {
        return COMMON_SPEC.isLoaded() ? SPAWN_CHUNK_RADIUS.get() : 0;
    }

    public static boolean fixSpawnProgressLogSpam() {
        return enabledOrUnloaded(COMMON_SPEC, FIX_SPAWN_PROGRESS_LOG_SPAM);
    }

    public static List<? extends String> terrainAdaptationExemptTemplates() {
        return listOrEmpty(COMMON_SPEC, TERRAIN_ADAPTATION_EXEMPT_TEMPLATES);
    }

    public static boolean preventLostCitiesLitChunkWrites() {
        return enabledOrUnloaded(COMMON_SPEC, PREVENT_LOSTCITIES_LIT_CHUNK_WRITES);
    }

    public static boolean keepLostCitiesQueuedSteps() {
        return enabledOrUnloaded(COMMON_SPEC, KEEP_LOSTCITIES_QUEUED_STEPS);
    }

    public static boolean debugLostCitiesLoot() {
        return COMMON_SPEC.isLoaded() && DEBUG_LOSTCITIES_LOOT.get();
    }

    public static boolean createLostCitiesBlockEntities() {
        return enabledOrUnloaded(COMMON_SPEC, CREATE_LOSTCITIES_BLOCK_ENTITIES);
    }

    public static boolean recalcLostCitiesSectionCounts() {
        return enabledOrUnloaded(COMMON_SPEC, RECALC_LOSTCITIES_SECTION_COUNTS);
    }

    public static boolean keepLostCitiesAttachedBlocks() {
        return enabledOrUnloaded(COMMON_SPEC, KEEP_LOSTCITIES_ATTACHED_BLOCKS);
    }

    public static boolean vanillaLostCitiesConnections() {
        return enabledOrUnloaded(COMMON_SPEC, VANILLA_LOSTCITIES_CONNECTIONS);
    }

    public static double parkedTrainStationChance() {
        return COMMON_SPEC.isLoaded() ? PARKED_TRAIN_STATION_CHANCE.get() : PARKED_TRAIN_STATION_CHANCE.getDefault();
    }

    public static double parkedTrainTunnelChance() {
        return COMMON_SPEC.isLoaded() ? PARKED_TRAIN_TUNNEL_CHANCE.get() : PARKED_TRAIN_TUNNEL_CHANCE.getDefault();
    }

    public static int railwayCityReach() {
        return COMMON_SPEC.isLoaded() ? RAILWAY_CITY_REACH.get() : RAILWAY_CITY_REACH.getDefault();
    }

    public static boolean letPickupMobsDespawn() {
        return enabledOrUnloaded(COMMON_SPEC, LET_PICKUP_MOBS_DESPAWN);
    }

    public static boolean mountsFollowTeleports() {
        return enabledOrUnloaded(COMMON_SPEC, MOUNTS_FOLLOW_TELEPORTS);
    }

    public static boolean keepMemoryCardOwner() {
        return enabledOrUnloaded(COMMON_SPEC, KEEP_MEMORY_CARD_OWNER);
    }

    public static List<? extends String> divisionRitualDimensions() {
        return listOrEmpty(COMMON_SPEC, DIVISION_RITUAL_DIMENSIONS);
    }

    public static List<? extends String> biolithOverworldDimensions() {
        return listOrEmpty(COMMON_SPEC, BIOLITH_OVERWORLD_DIMENSIONS);
    }

    public static String untaggedItemEra() {
        return stringOrDefault(SERVER_SPEC, UNTAGGED_ITEM_ERA, DEFAULT_UNTAGGED_ITEM_ERA);
    }

    public static boolean blockContainerItems() {
        return enabledOrUnloaded(SERVER_SPEC, BLOCK_CONTAINER_ITEMS);
    }

    public static boolean questRewardEraGate() {
        return enabledOrUnloaded(SERVER_SPEC, QUEST_REWARD_ERA_GATE);
    }

    public static boolean ae2EraGate() {
        return enabledOrUnloaded(SERVER_SPEC, AE2_ERA_GATE);
    }

    public static boolean mekanismEraGate() {
        return enabledOrUnloaded(SERVER_SPEC, MEKANISM_ERA_GATE);
    }

    public static boolean rftoolsStorageEraGate() {
        return true;
    }

    public static boolean integratedDynamicsEraGate() {
        return enabledOrUnloaded(SERVER_SPEC, INTEGRATED_DYNAMICS_ERA_GATE);
    }

    public static boolean modularRoutersEraGate() {
        return enabledOrUnloaded(SERVER_SPEC, MODULAR_ROUTERS_ERA_GATE);
    }

    public static boolean fluxNetworksEraGate() {
        return enabledOrUnloaded(SERVER_SPEC, FLUX_NETWORKS_ERA_GATE);
    }

    public static boolean pneumaticCraftEraGate() {
        return enabledOrUnloaded(SERVER_SPEC, PNEUMATICCRAFT_ERA_GATE);
    }

    public static boolean advancedPeripheralsEraGate() {
        return enabledOrUnloaded(SERVER_SPEC, ADVANCED_PERIPHERALS_ERA_GATE);
    }

    public static boolean justDireThingsEraGate() {
        return enabledOrUnloaded(SERVER_SPEC, JUSTDIRETHINGS_ERA_GATE);
    }

    public static boolean contraptionToolStress() {
        return enabledOrUnloaded(SERVER_SPEC, CONTRAPTION_TOOL_STRESS);
    }

    public static boolean blockToolsOnCartsAndTrains() {
        return enabledOrUnloaded(SERVER_SPEC, BLOCK_TOOLS_ON_CARTS_AND_TRAINS);
    }

    public static double harvesterStressImpact() {
        return serverValue(HARVESTER_STRESS_IMPACT);
    }

    public static boolean patrolEnabled() {
        return serverValue(PATROL_ENABLED);
    }

    public static int patrolRollMinutes() {
        return serverValue(PATROL_ROLL_MINUTES);
    }

    public static double patrolBaseChance() {
        return serverValue(PATROL_BASE_CHANCE);
    }

    public static double patrolReadingBonus() {
        return serverValue(PATROL_READING_BONUS);
    }

    public static double patrolMaxChance() {
        return serverValue(PATROL_MAX_CHANCE);
    }

    public static double patrolTemporalChance() {
        return serverValue(PATROL_TEMPORAL_CHANCE);
    }

    public static int patrolTemporalWindowMinutes() {
        return serverValue(PATROL_TEMPORAL_WINDOW_MINUTES);
    }

    public static int patrolCooldownMinutes() {
        return serverValue(PATROL_COOLDOWN_MINUTES);
    }

    public static int patrolEndDistance() {
        return serverValue(PATROL_END_DISTANCE);
    }

    public static int patrolTimeoutSeconds() {
        return serverValue(PATROL_TIMEOUT_SECONDS);
    }

    public static int patrolSealSeconds() {
        return serverValue(PATROL_SEAL_SECONDS);
    }

    public static double goldenChickenBreedChance() {
        return serverValue(GOLDEN_CHICKEN_BREED_CHANCE);
    }

    public static boolean irregularImplementsEraGate() {
        return enabledOrUnloaded(SERVER_SPEC, IRREGULAR_IMPLEMENTS_ERA_GATE);
    }

    public static boolean excessiveUtilitiesEraGate() {
        return enabledOrUnloaded(SERVER_SPEC, EXCESSIVE_UTILITIES_ERA_GATE);
    }

    public static boolean rftoolsBuilderEraGate() {
        return enabledOrUnloaded(SERVER_SPEC, RFTOOLS_BUILDER_ERA_GATE);
    }

    public static boolean nautecEraGate() {
        return enabledOrUnloaded(SERVER_SPEC, NAUTEC_ERA_GATE);
    }

    public static String wirelessEnergyMinEra() {
        return stringOrDefault(SERVER_SPEC, WIRELESS_ENERGY_MIN_ERA, DEFAULT_WIRELESS_ENERGY_MIN_ERA);
    }

    public static boolean crossEraTravelGuard() {
        return enabledOrUnloaded(SERVER_SPEC, CROSS_ERA_TRAVEL_GUARD);
    }

    public static List<? extends String> anomalyHostDimensions() {
        return listOrEmpty(SERVER_SPEC, ANOMALY_HOST_DIMENSIONS);
    }

    public static List<? extends String> blockedDimensions() {
        return listOrEmpty(SERVER_SPEC, BLOCKED_DIMENSIONS);
    }

    public static List<? extends String> travelExemptDimensionTypes() {
        return listOrEmpty(SERVER_SPEC, TRAVEL_EXEMPT_DIMENSION_TYPES);
    }

    public static List<? extends String> dimensionViewDistances() {
        return serverValue(DIMENSION_VIEW_DISTANCES);
    }

    public static List<? extends String> travelEscapeExemptDimensions() {
        return SERVER_SPEC.isLoaded() ? TRAVEL_ESCAPE_EXEMPT_DIMENSIONS.get() : List.of("minecraft:overworld");
    }

    public static boolean creativeBypassesEraGuard() {
        return enabledOrUnloaded(SERVER_SPEC, CREATIVE_BYPASSES_ERA_GUARD);
    }

    public static int firepitBaseDuration() {
        return FIREPIT_BASE_DURATION.get();
    }

    public static int firepitAdditionalBlockTime() {
        return FIREPIT_ADDITIONAL_BLOCK_TIME.get();
    }

    public static int boneWhistleCooldown() {
        return serverValue(BONE_WHISTLE_COOLDOWN);
    }
}
