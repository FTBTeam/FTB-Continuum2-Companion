package dev.ftb.mods.ftbcontinuum2companion;

import java.util.List;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class CompanionConfig {
    public static final ModConfigSpec COMMON_SPEC;
    public static final ModConfigSpec CLIENT_SPEC;
    public static final ModConfigSpec SERVER_SPEC;

    private static final String DEFAULT_UNTAGGED_ITEM_ERA = "future";
    private static final ModConfigSpec.ConfigValue<String> UNTAGGED_ITEM_ERA;

    private static final ModConfigSpec.BooleanValue STUB_CONDITION_DISABLED_FEATURES;
    private static final ModConfigSpec.BooleanValue TOLERATE_CORRUPT_LIGHT_DATA;
    private static final ModConfigSpec.BooleanValue TOLERATE_INVALID_BLOCK_ENTITIES;
    private static final ModConfigSpec.BooleanValue GUARD_OVERSIZED_VEHICLE_BOUNDING_BOX;
    private static final ModConfigSpec.BooleanValue BYPASS_BUCKETLIB_INFINITY_LOOKUP;
    private static final ModConfigSpec.BooleanValue PREVENT_LOSTCITIES_LIT_CHUNK_WRITES;
    private static final ModConfigSpec.BooleanValue RECALC_LOSTCITIES_SECTION_COUNTS;
    private static final ModConfigSpec.BooleanValue TOLERATE_GTCEU_INDICATOR_ERRORS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> BIOLITH_OVERWORLD_DIMENSIONS;
    private static final ModConfigSpec.BooleanValue DISABLE_RESEARCHD_JOIN_MESSAGE;

    static {
        ModConfigSpec.Builder common = new ModConfigSpec.Builder();

        common.push("worldgen");
        STUB_CONDITION_DISABLED_FEATURES = common
            .comment("Register no-op stubs for configured/placed features that were disabled via neoforge:false conditions, so mod code hard-referencing them cannot crash")
            .define("stub_condition_disabled_features", true);
        TOLERATE_CORRUPT_LIGHT_DATA = common
            .comment("Tolerate missing light data sections instead of letting the light engine die and permanently stall chunk generation")
            .define("tolerate_corrupt_light_data", true);
        TOLERATE_INVALID_BLOCK_ENTITIES = common
            .comment("Drop a block entity that throws while loading from disk instead of failing the whole chunk. Usually a leftover from a mod that was removed or changed its data format between pack versions")
            .define("tolerate_invalid_block_entities", true);
        common.pop();

        common.push("compat");
        GUARD_OVERSIZED_VEHICLE_BOUNDING_BOX = common
            .comment("Substitute a small finite box when a ridden vehicle reports a non-finite or absurdly large bounding box during vehicle movement packets. VanillaBackport's flying Happy Ghast reports AABB.INFINITE, and the collision check that runs on every movement packet then sweeps an unbounded entity query")
            .define("guard_oversized_vehicle_bounding_box", true);
        BYPASS_BUCKETLIB_INFINITY_LOOKUP = common
            .comment("Short-circuit BucketLib's infinity-enchantment check, which calls VanillaRegistries.createLookup() on first use and bootstraps the entire vanilla registry set including the multi-noise biome parameter lists. With this pack's biome count that stalls the client for minutes during JEI's recipe rebuild on world join",
                "Only set this to false if bucketlib-server.toml has infinityEnchantmentEnabled = true, since the bypass reports the enchantment as absent")
            .define("bypass_bucketlib_infinity_lookup", true);
        common.pop();

        common.push("lostcities");
        PREVENT_LOSTCITIES_LIT_CHUNK_WRITES = common
            .comment("Prevent Lost Cities from writing blocks into already-lit neighbor chunks (border vines and cross-chunk shape updates), the root cause of its light corruption")
            .define("prevent_lit_chunk_writes", true);
        RECALC_LOSTCITIES_SECTION_COUNTS = common
            .comment("Recalculate LevelChunkSection block counters after Lost Cities finishes writing a chunk. Its SectionCache writes sections from worldgen threads via setBlockState(.., false), and the nonEmptyBlockCount short is mutated outside that lock, so concurrent writes lose increments. A section whose counter reaches 0 reports air for every block it holds: invisible, no collision, no interaction, until a relog reloads it from disk and recalculates")
            .define("recalc_section_counts", true);
        common.pop();

        common.push("gtceu");
        TOLERATE_GTCEU_INDICATOR_ERRORS = common
            .comment("Skip GTCEU ore surface indicators for a chunk instead of crashing when they probe outside the worldgen region")
            .define("tolerate_ore_indicator_errors", true);
        common.pop();

        common.push("biolith");
        BIOLITH_OVERWORLD_DIMENSIONS = common
            .comment("Dimensions whose biome sources are registered with Biolith as overworld-type so its biome injections (e.g. Quark cave biomes) apply there")
            .defineListAllowEmpty("overworld_type_dimensions", List.of("ftb:prehistoric"),
                o -> o instanceof String s && s.contains(":"));
        common.pop();

        COMMON_SPEC = common.build();

        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        client.push("messages");
        DISABLE_RESEARCHD_JOIN_MESSAGE = client
            .comment("Force-disable the Researchd alpha welcome broadcast (its own config toggle is non-functional due to a PortingDeadLibs bug)")
            .define("disable_researchd_join_message", true);
        client.pop();
        CLIENT_SPEC = client.build();

        ModConfigSpec.Builder server = new ModConfigSpec.Builder();
        server.push("time_vault");
        UNTAGGED_ITEM_ERA = server
            .comment("Origin era recorded for items carrying no #ftb:era/* tag. An item is reachable from its origin era and every era after it, so future means an untagged item is reachable from the Future era only",
                "future is the correct default because it is safe and cheap to author: the tagging job becomes the small prehistoric and modern allowlists, and anything you forget to tag stays locked to the Future rather than leaking backwards and breaking progression",
                "Setting this to prehistoric inverts that - every untagged item becomes reachable from every era, which effectively disables gating until the whole registry is tagged",
                "This is a SERVER config so it syncs to clients; the client resolves eras locally to predict slot placement and a per-side difference would show as flicker")
            .define("untagged_item_era", DEFAULT_UNTAGGED_ITEM_ERA);
        server.pop();
        SERVER_SPEC = server.build();
    }

    private CompanionConfig() {
    }

    public static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, COMMON_SPEC);
        container.registerConfig(ModConfig.Type.SERVER, SERVER_SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            container.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
        }
    }

    public static boolean stubConditionDisabledFeatures() {
        return !COMMON_SPEC.isLoaded() || STUB_CONDITION_DISABLED_FEATURES.get();
    }

    public static boolean tolerateCorruptLightData() {
        return !COMMON_SPEC.isLoaded() || TOLERATE_CORRUPT_LIGHT_DATA.get();
    }

    public static boolean tolerateInvalidBlockEntities() {
        return !COMMON_SPEC.isLoaded() || TOLERATE_INVALID_BLOCK_ENTITIES.get();
    }

    public static boolean guardOversizedVehicleBoundingBox() {
        return !COMMON_SPEC.isLoaded() || GUARD_OVERSIZED_VEHICLE_BOUNDING_BOX.get();
    }

    public static boolean bypassBucketLibInfinityLookup() {
        return !COMMON_SPEC.isLoaded() || BYPASS_BUCKETLIB_INFINITY_LOOKUP.get();
    }

    public static boolean preventLostCitiesLitChunkWrites() {
        return !COMMON_SPEC.isLoaded() || PREVENT_LOSTCITIES_LIT_CHUNK_WRITES.get();
    }

    public static boolean recalcLostCitiesSectionCounts() {
        return !COMMON_SPEC.isLoaded() || RECALC_LOSTCITIES_SECTION_COUNTS.get();
    }

    public static boolean tolerateGtceuIndicatorErrors() {
        return !COMMON_SPEC.isLoaded() || TOLERATE_GTCEU_INDICATOR_ERRORS.get();
    }

    public static List<? extends String> biolithOverworldDimensions() {
        return COMMON_SPEC.isLoaded() ? BIOLITH_OVERWORLD_DIMENSIONS.get() : List.of();
    }

    public static String untaggedItemEra() {
        return SERVER_SPEC.isLoaded() ? UNTAGGED_ITEM_ERA.get() : DEFAULT_UNTAGGED_ITEM_ERA;
    }

    public static boolean disableResearchdJoinMessage() {
        return !CLIENT_SPEC.isLoaded() || DISABLE_RESEARCHD_JOIN_MESSAGE.get();
    }
}
