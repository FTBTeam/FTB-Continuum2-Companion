package dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein;

import com.mojang.serialization.Codec;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WaterlilyBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacementContext;

public final class OreVeinFeature extends Feature<NoneFeatureConfiguration> {
    private static final Map<ResourceKey<Level>, VeinContext> CONTEXTS = new ConcurrentHashMap<>();
    private static final Map<String, java.util.concurrent.atomic.LongAdder> PLACEMENT_AUDIT = new ConcurrentHashMap<>();

    private static final int GROUND_ATTEMPTS = 16;

    private static volatile boolean auditing = false;

    private static final TagKey<Block> INDICATOR_GROUND = BlockTags.create(
            ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, "vein_indicator_ground"));
    private static final TagKey<Block> INDICATOR_STONE = BlockTags.create(
            ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, "vein_indicator_stone"));

    public static void startAudit() {
        PLACEMENT_AUDIT.clear();
        auditing = true;
    }

    public static void stopAudit() {
        auditing = false;
        PLACEMENT_AUDIT.clear();
    }

    public static boolean auditing() {
        return auditing;
    }

    public static Map<String, Long> auditSnapshot() {
        Map<String, Long> out = new java.util.TreeMap<>();
        PLACEMENT_AUDIT.forEach((k, v) -> out.put(k, v.sum()));
        return out;
    }

    private static volatile OreVeinCache cache = new OreVeinCache(256);

    public OreVeinFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    public static void reset() {
        cache = new OreVeinCache(CompanionConfig.oreVeinCacheSize());
        CONTEXTS.clear();
        stopAudit();
    }

    public static String debugCell(net.minecraft.server.level.ServerLevel level, int cx, int cz) {
        ResourceKey<Level> dimension = level.dimension();
        Registry<OreVeinDefinition> registry = level.registryAccess().registryOrThrow(OreVeins.REGISTRY_KEY);
        List<Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition>> candidates = new ArrayList<>();
        for (Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition> entry : registry.entrySet()) {
            OreVeinDefinition definition = entry.getValue();
            if (definition.canGenerate() && definition.isForDimension(dimension)) {
                candidates.add(entry);
            }
        }
        int offset = CompanionConfig.oreVeinRandomOffset();
        ChunkPos anchor = new ChunkPos(cx, cz);
        RandomSource random = new XoroshiroRandomSource(level.getSeed() ^ anchor.toLong());
        BlockPos center = anchor.getMiddleBlockPosition(64);
        if (offset > 0) {
            center = center.offset(random.nextInt(-offset, offset + 1), 0, random.nextInt(-offset, offset + 1));
        }
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        Holder<Biome> biome = surfaceBiome(level, generator, center);
        String biomeName = biome.unwrapKey().map(k -> k.location().toString()).orElse("?");
        int total = 0;
        StringBuilder eligible = new StringBuilder();
        for (Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition> entry : candidates) {
            if (entry.getValue().isForBiome(biome)) {
                total += entry.getValue().weight();
                if (eligible.length() > 0) {
                    eligible.append(",");
                }
                eligible.append(entry.getKey().location().getPath());
            }
        }
        if (total <= 0) {
            return center.getX() + "," + center.getZ() + "  " + biomeName + "  NONE_ELIGIBLE";
        }
        String chosen = choose(
                        level,
                        generator,
                        candidates,
                        random,
                        center,
                        biome,
                        CompanionConfig.oreVeinEmptyWeight(dimension))
                .map(choice -> choice.entry().getKey().location().getPath() + " y="
                        + choice.origin().getY())
                .orElse("NONE_FITS");
        return center.getX() + "," + center.getZ() + "  " + biomeName + "  ground="
                + groundHeight(level, generator, center) + "  eligible=[" + eligible + "]  chose=" + chosen;
    }

    private record Choice(Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition> entry, BlockPos origin) {}

    private static Optional<Choice> choose(
            WorldGenLevel level,
            ChunkGenerator generator,
            List<Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition>> candidates,
            RandomSource random,
            BlockPos center,
            Holder<Biome> biome,
            int emptyWeight) {
        List<Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition>> pool = new ArrayList<>();
        for (Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition> entry : candidates) {
            if (entry.getValue().isForBiome(biome)) {
                pool.add(entry);
            }
        }
        PlacementContext placement = new PlacementContext(level, generator, Optional.empty());
        Integer ground = null;
        boolean first = true;
        while (!pool.isEmpty()) {
            int total = 0;
            for (Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition> entry : pool) {
                total += entry.getValue().weight();
            }
            if (total <= 0) {
                return Optional.empty();
            }
            int roll = random.nextInt(first && emptyWeight > 0 ? total + emptyWeight : total);
            first = false;
            if (roll >= total) {
                return Optional.empty();
            }
            int index = -1;
            for (int i = 0; i < pool.size(); i++) {
                roll -= pool.get(i).getValue().weight();
                if (roll < 0) {
                    index = i;
                    break;
                }
            }
            if (index < 0) {
                return Optional.empty();
            }
            Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition> chosen = pool.get(index);
            OreVeinDefinition definition = chosen.getValue();
            if (definition.groundCover().isEmpty()) {
                return definition
                        .heightRange()
                        .getPositions(placement, random, center)
                        .findFirst()
                        .map(origin -> new Choice(chosen, origin));
            }
            if (ground == null) {
                ground = groundHeight(level, generator, center);
            }
            int ceiling = ground - definition.groundCover().get();
            for (int attempt = 0; attempt < GROUND_ATTEMPTS; attempt++) {
                Optional<BlockPos> origin = definition
                        .heightRange()
                        .getPositions(placement, random, center)
                        .findFirst();
                if (origin.isPresent() && origin.get().getY() <= ceiling) {
                    return Optional.of(new Choice(chosen, origin.get()));
                }
            }
            pool.remove(index);
        }
        return Optional.empty();
    }

    private static int groundHeight(WorldGenLevel level, ChunkGenerator generator, BlockPos center) {
        RandomState randomState = level.getLevel().getChunkSource().randomState();
        return generator.getBaseHeight(
                center.getX(), center.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        ResourceKey<Level> dimension = level.getLevel().dimension();
        Registry<OreVeinDefinition> registry = level.registryAccess().registryOrThrow(OreVeins.REGISTRY_KEY);
        List<Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition>> candidates = new ArrayList<>();
        int maxRadius = 0;
        for (Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition> entry : registry.entrySet()) {
            OreVeinDefinition definition = entry.getValue();
            if (definition.canGenerate() && definition.isForDimension(dimension)) {
                candidates.add(entry);
                maxRadius = Math.max(
                        maxRadius, definition.generator().horizontalRadius(definition) + definition.indicatorRadius());
            }
        }
        if (candidates.isEmpty()) {
            return false;
        }
        int grid = CompanionConfig.oreVeinGridSize();
        int offset = CompanionConfig.oreVeinRandomOffset();
        int search = Mth.ceil((maxRadius + offset) / 16.0) + 1;
        ChunkPos chunk = new ChunkPos(ctx.origin());
        VeinContext context = CONTEXTS.computeIfAbsent(
                dimension,
                key -> VeinContext.create(level.getSeed(), level.getMinBuildHeight(), level.getMaxBuildHeight()));
        boolean placed = false;
        for (int cx = chunk.x - search; cx <= chunk.x + search; cx++) {
            if (Math.floorMod(cx, grid) != 0) {
                continue;
            }
            for (int cz = chunk.z - search; cz <= chunk.z + search; cz++) {
                if (Math.floorMod(cz, grid) != 0) {
                    continue;
                }
                ChunkPos anchor = new ChunkPos(cx, cz);
                OreVeinCache.CellKey key = new OreVeinCache.CellKey(dimension, cx, cz);
                Optional<GeneratedVein> vein = cache.get(
                        key,
                        () -> generateCell(
                                level,
                                ctx.chunkGenerator(),
                                context,
                                candidates,
                                anchor,
                                offset,
                                CompanionConfig.oreVeinEmptyWeight(dimension)));
                if (vein.isPresent()) {
                    placed |= placeVein(level, chunk, vein.get());
                }
            }
        }
        return placed;
    }

    private static Holder<Biome> surfaceBiome(WorldGenLevel level, ChunkGenerator generator, BlockPos center) {
        RandomState randomState = level.getLevel().getChunkSource().randomState();
        int surface = generator.getBaseHeight(
                center.getX(), center.getZ(), Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
        int y = Mth.clamp(surface - 1, level.getMinBuildHeight(), level.getMaxBuildHeight() - 1);
        return level.getUncachedNoiseBiome(
                QuartPos.fromBlock(center.getX()), QuartPos.fromBlock(y), QuartPos.fromBlock(center.getZ()));
    }

    private static Optional<GeneratedVein> generateCell(
            WorldGenLevel level,
            ChunkGenerator generator,
            VeinContext context,
            List<Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition>> candidates,
            ChunkPos anchor,
            int offset,
            int emptyWeight) {
        RandomSource random = new XoroshiroRandomSource(context.seed() ^ anchor.toLong());
        BlockPos center = anchor.getMiddleBlockPosition(64);
        if (offset > 0) {
            center = center.offset(random.nextInt(-offset, offset + 1), 0, random.nextInt(-offset, offset + 1));
        }
        Holder<Biome> biome = surfaceBiome(level, generator, center);
        Optional<Choice> choice = choose(level, generator, candidates, random, center, biome, emptyWeight);
        if (choice.isEmpty()) {
            return Optional.empty();
        }
        OreVeinDefinition definition = choice.get().entry().getValue();
        BlockPos origin = choice.get().origin();
        Map<BlockPos, Block> blocks = definition.generator().generate(context, random, definition, origin);
        List<GeneratedVein.IndicatorPlacement> indicators = new ArrayList<>();
        for (IndicatorDefinition indicator : definition.indicators()) {
            for (BlockPos column : indicator.columns(random, origin)) {
                indicators.add(new GeneratedVein.IndicatorPlacement(column, indicator));
            }
        }
        ResourceLocation id = choice.get().entry().getKey().location();
        return Optional.of(GeneratedVein.of(id, definition, origin, blocks, indicators));
    }

    private boolean placeVein(WorldGenLevel level, ChunkPos chunk, GeneratedVein vein) {
        OreVeinDefinition definition = vein.definition();
        RandomSource random = new XoroshiroRandomSource(
                level.getSeed() ^ chunk.toLong() ^ vein.center().asLong());
        boolean placed = false;
        Set<Long> oreColumns = new HashSet<>();
        for (GeneratedVein.OrePlacement placement : vein.blocksIn(chunk)) {
            BlockPos pos = placement.pos();
            BlockState current = level.getBlockState(pos);
            if (!definition.layer().accepts(current)) {
                continue;
            }
            float discard = definition.discardChanceOnAirExposure();
            if (discard > 0.0F && random.nextFloat() < discard && isAdjacentToAir(level::getBlockState, pos)) {
                continue;
            }
            BlockState result = VeinTarget.stateFor(placement.block(), current);
            level.setBlock(pos, result, 2);
            oreColumns.add(ChunkPos.asLong(pos.getX(), pos.getZ()));
            if (auditing) {
                PLACEMENT_AUDIT
                        .computeIfAbsent(
                                vein.id() + "	"
                                        + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(
                                                result.getBlock())
                                        + "	y=" + pos.getY(),
                                k -> new java.util.concurrent.atomic.LongAdder())
                        .increment();
            }
            placed = true;
        }
        if (CompanionConfig.oreVeinIndicators()) {
            for (GeneratedVein.IndicatorPlacement placement : vein.indicatorsIn(chunk)) {
                BlockPos column = placement.column();
                if (oreColumns.contains(ChunkPos.asLong(column.getX(), column.getZ()))) {
                    placed |= placeIndicator(level, placement);
                }
            }
        }
        return placed;
    }

    private static boolean placeIndicator(WorldGenLevel level, GeneratedVein.IndicatorPlacement placement) {
        BlockPos column = placement.column();
        BlockPos target =
                switch (placement.indicator().placement()) {
                    case SURFACE -> findSurfaceTarget(level, column);
                    case ABOVE -> findAir(level, column, 1);
                    case BELOW -> findAir(level, column, -1);
                };
        if (target == null || level.isOutsideBuildHeight(target)) {
            return false;
        }
        if (!level.getBlockState(target).isAir()) {
            return false;
        }
        BlockState state = placement.indicator().block().defaultBlockState();
        if (!state.canSurvive(level, target)
                && !(placement.indicator().placement() != IndicatorDefinition.Placement.BELOW
                        && swapGroundForIndicator(level, target, state))) {
            return false;
        }
        level.setBlock(target, state, 2);
        return true;
    }

    private static boolean swapGroundForIndicator(WorldGenLevel level, BlockPos target, BlockState state) {
        BlockPos support = target.below();
        BlockState ground = level.getBlockState(support);
        BlockState replacement = groundReplacement(level, support, ground, state);
        if (replacement == null) {
            return false;
        }
        level.setBlock(support, replacement, 2);
        if (state.canSurvive(level, target)) {
            return true;
        }
        level.setBlock(support, ground, 2);
        return false;
    }

    private static BlockState groundReplacement(
            WorldGenLevel level, BlockPos support, BlockState ground, BlockState state) {
        boolean stone = ground.is(INDICATOR_STONE);
        if (!stone && !ground.is(INDICATOR_GROUND)) {
            return null;
        }
        if (!(state.getBlock() instanceof WaterlilyBlock)) {
            return stone ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
        }
        if (!stone || !level.getBlockState(support.below()).isSolid()) {
            return null;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!level.getBlockState(support.relative(side)).isSolid()) {
                return null;
            }
        }
        return Blocks.WATER.defaultBlockState();
    }

    private static BlockPos findSurfaceTarget(WorldGenLevel level, BlockPos column) {
        BlockPos groundTarget =
                column.atY(level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, column.getX(), column.getZ()));
        if (level.getBlockState(groundTarget).isAir()) {
            return groundTarget;
        }
        return column.atY(level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()));
    }

    private static BlockPos findAir(WorldGenLevel level, BlockPos start, int step) {
        BlockPos.MutableBlockPos cursor = start.mutable();
        int limit = step > 0 ? level.getMaxBuildHeight() - start.getY() : start.getY() - level.getMinBuildHeight();
        for (int i = 0; i < limit; i++) {
            BlockPos support = step > 0 ? cursor.below() : cursor.above();
            if (level.getBlockState(cursor).isAir()
                    && level.getBlockState(support).isSolid()) {
                return cursor.immutable();
            }
            cursor.move(0, step, 0);
        }
        return null;
    }
}
