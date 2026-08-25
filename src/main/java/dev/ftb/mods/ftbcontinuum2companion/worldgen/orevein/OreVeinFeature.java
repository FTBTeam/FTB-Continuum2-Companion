package dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.serialization.Codec;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacementContext;

public final class OreVeinFeature extends Feature<NoneFeatureConfiguration> {
    private static final Map<Long, VeinContext> CONTEXTS = new ConcurrentHashMap<>();
    private static volatile OreVeinCache cache = new OreVeinCache(256);

    public OreVeinFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    public static void reset() {
        cache = new OreVeinCache(CompanionConfig.oreVeinCacheSize());
        CONTEXTS.clear();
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
                maxRadius = Math.max(maxRadius, definition.generator().horizontalRadius(definition) + definition.indicatorRadius());
            }
        }
        if (candidates.isEmpty()) {
            return false;
        }
        int grid = CompanionConfig.oreVeinGridSize();
        int offset = CompanionConfig.oreVeinRandomOffset();
        int search = Mth.ceil((maxRadius + offset) / 16.0) + 1;
        ChunkPos chunk = new ChunkPos(ctx.origin());
        VeinContext context = CONTEXTS.computeIfAbsent(level.getSeed(),
            seed -> VeinContext.create(seed, level.getMinBuildHeight(), level.getMaxBuildHeight()));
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
                Optional<GeneratedVein> vein = cache.get(key,
                    () -> generateCell(level, ctx.chunkGenerator(), context, candidates, anchor, offset));
                if (vein.isPresent()) {
                    placed |= placeVein(level, chunk, vein.get());
                }
            }
        }
        return placed;
    }

    private static Optional<GeneratedVein> generateCell(WorldGenLevel level, ChunkGenerator generator, VeinContext context,
                                                        List<Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition>> candidates,
                                                        ChunkPos anchor, int offset) {
        RandomSource random = new XoroshiroRandomSource(context.seed() ^ anchor.toLong());
        BlockPos center = anchor.getMiddleBlockPosition(64);
        if (offset > 0) {
            center = center.offset(random.nextInt(-offset, offset + 1), 0, random.nextInt(-offset, offset + 1));
        }
        Holder<Biome> biome = level.getUncachedNoiseBiome(
            QuartPos.fromBlock(center.getX()), QuartPos.fromBlock(center.getY()), QuartPos.fromBlock(center.getZ()));
        int total = 0;
        for (Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition> entry : candidates) {
            if (entry.getValue().isForBiome(biome)) {
                total += entry.getValue().weight();
            }
        }
        if (total <= 0) {
            return Optional.empty();
        }
        int roll = random.nextInt(total);
        Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition> chosen = null;
        for (Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition> entry : candidates) {
            if (!entry.getValue().isForBiome(biome)) {
                continue;
            }
            roll -= entry.getValue().weight();
            if (roll < 0) {
                chosen = entry;
                break;
            }
        }
        if (chosen == null) {
            return Optional.empty();
        }
        OreVeinDefinition definition = chosen.getValue();
        Optional<BlockPos> origin = definition.heightRange()
            .getPositions(new PlacementContext(level, generator, Optional.empty()), random, center)
            .findFirst();
        if (origin.isEmpty()) {
            return Optional.empty();
        }
        Map<BlockPos, Block> blocks = definition.generator().generate(context, random, definition, origin.get());
        List<GeneratedVein.IndicatorPlacement> indicators = new ArrayList<>();
        for (IndicatorDefinition indicator : definition.indicators()) {
            for (BlockPos column : indicator.columns(random, origin.get())) {
                indicators.add(new GeneratedVein.IndicatorPlacement(column, indicator));
            }
        }
        ResourceLocation id = chosen.getKey().location();
        return Optional.of(GeneratedVein.of(id, definition, origin.get(), blocks, indicators));
    }

    private boolean placeVein(WorldGenLevel level, ChunkPos chunk, GeneratedVein vein) {
        OreVeinDefinition definition = vein.definition();
        RandomSource random = new XoroshiroRandomSource(level.getSeed() ^ chunk.toLong() ^ vein.center().asLong());
        boolean placed = false;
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
            level.setBlock(pos, VeinTarget.stateFor(placement.block(), current), 2);
            placed = true;
        }
        if (CompanionConfig.oreVeinIndicators()) {
            for (GeneratedVein.IndicatorPlacement placement : vein.indicatorsIn(chunk)) {
                placed |= placeIndicator(level, placement);
            }
        }
        return placed;
    }

    private static boolean placeIndicator(WorldGenLevel level, GeneratedVein.IndicatorPlacement placement) {
        BlockPos column = placement.column();
        BlockPos target = switch (placement.indicator().placement()) {
            case SURFACE -> column.atY(level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, column.getX(), column.getZ()));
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
        if (!state.canSurvive(level, target)) {
            return false;
        }
        level.setBlock(target, state, 2);
        return true;
    }

    private static BlockPos findAir(WorldGenLevel level, BlockPos start, int step) {
        BlockPos.MutableBlockPos cursor = start.mutable();
        int limit = step > 0 ? level.getMaxBuildHeight() - start.getY() : start.getY() - level.getMinBuildHeight();
        for (int i = 0; i < limit; i++) {
            BlockPos support = step > 0 ? cursor.below() : cursor.above();
            if (level.getBlockState(cursor).isAir() && level.getBlockState(support).isSolid()) {
                return cursor.immutable();
            }
            cursor.move(0, step, 0);
        }
        return null;
    }
}
