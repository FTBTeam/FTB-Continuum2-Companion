package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.material.Fluids;

public class VolcanoPiece extends StructurePiece {
    private static final double FLARE = 1.18;
    private static final double CRATER_RIM_BAND = 2.5;
    private static final double FLOW_CRATER_BAND = 2.2;
    private static final double PROFILE_EXPONENT = 1.35;
    private static final double EDGE_JITTER_RANGE = 6.0;
    private static final double ASH_CHANCE_CAP = 0.85;
    private static final double FLOW_STEP = 0.8;
    private static final double FLOW_WOBBLE = 0.12;
    private static final long FLOW_SEED_MIX = 0x9E3779B97F4A7C15L;

    private final int centerX;
    private final int centerZ;
    private final int surfaceY;
    private final int baseRadius;
    private final int coneHeight;
    private final int sphereRadius;
    private final int sphereDepth;
    private final long shapeSeed;
    private final BlockStateProvider cone;
    private final BlockStateProvider ash;
    private final BlockStateProvider vent;
    private final BlockStateProvider lava;

    public VolcanoPiece(
            int centerX,
            int centerZ,
            int surfaceY,
            int baseRadius,
            int coneHeight,
            int sphereRadius,
            int sphereDepth,
            long shapeSeed,
            BlockStateProvider cone,
            BlockStateProvider ash,
            BlockStateProvider vent,
            BlockStateProvider lava) {
        super(
                CompanionWorldgen.VOLCANO_PIECE.get(),
                0,
                makeBox(centerX, centerZ, surfaceY, baseRadius, coneHeight, sphereRadius, sphereDepth));
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.surfaceY = surfaceY;
        this.baseRadius = baseRadius;
        this.coneHeight = coneHeight;
        this.sphereRadius = sphereRadius;
        this.sphereDepth = sphereDepth;
        this.shapeSeed = shapeSeed;
        this.cone = cone;
        this.ash = ash;
        this.vent = vent;
        this.lava = lava;
    }

    public VolcanoPiece(CompoundTag tag) {
        super(CompanionWorldgen.VOLCANO_PIECE.get(), tag);
        this.centerX = tag.getInt("CX");
        this.centerZ = tag.getInt("CZ");
        this.surfaceY = tag.getInt("SurfaceY");
        this.baseRadius = tag.getInt("BaseRadius");
        this.coneHeight = tag.getInt("ConeHeight");
        this.sphereRadius = tag.getInt("SphereRadius");
        this.sphereDepth = tag.getInt("SphereDepth");
        this.shapeSeed = tag.getLong("ShapeSeed");
        this.cone = decode(tag.get("Cone"));
        this.ash = decode(tag.get("Ash"));
        this.vent = decode(tag.get("Vent"));
        this.lava = decode(tag.get("Lava"));
    }

    private static int skirtWidth(int radius) {
        return Math.max(6, radius / 3);
    }

    private static int groundRadius(int radius) {
        return (int) Math.ceil(radius * FLARE) + 3;
    }

    private static int placementOuter(int radius) {
        return groundRadius(radius) + skirtWidth(radius);
    }

    private static BoundingBox makeBox(
            int cx, int cz, int surfaceY, int radius, int height, int sphereRadius, int sphereDepth) {
        int outer = placementOuter(radius) + 1;
        return new BoundingBox(
                cx - outer,
                surfaceY - sphereDepth - sphereRadius - 4,
                cz - outer,
                cx + outer,
                surfaceY + height + 8,
                cz + outer);
    }

    private static Tag encode(BlockStateProvider provider) {
        return BlockStateProvider.CODEC.encodeStart(NbtOps.INSTANCE, provider).getOrThrow();
    }

    private static BlockStateProvider decode(Tag tag) {
        return BlockStateProvider.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("CX", centerX);
        tag.putInt("CZ", centerZ);
        tag.putInt("SurfaceY", surfaceY);
        tag.putInt("BaseRadius", baseRadius);
        tag.putInt("ConeHeight", coneHeight);
        tag.putInt("SphereRadius", sphereRadius);
        tag.putInt("SphereDepth", sphereDepth);
        tag.putLong("ShapeSeed", shapeSeed);
        tag.put("Cone", encode(cone));
        tag.put("Ash", encode(ash));
        tag.put("Vent", encode(vent));
        tag.put("Lava", encode(lava));
    }

    private RandomSource columnRandom(int x, int z) {
        return RandomSource.create(shapeSeed ^ (x * 341873128712L + z * 132897987541L));
    }

    private int craterRadius() {
        return Math.max(3, baseRadius / 5);
    }

    private double columnEdge(RandomSource col) {
        return baseRadius + col.nextDouble() * EDGE_JITTER_RANGE - EDGE_JITTER_RANGE / 2.0;
    }

    private double horizontalDistance(int x, int z) {
        return Math.sqrt((double) (x - centerX) * (x - centerX) + (double) (z - centerZ) * (z - centerZ));
    }

    private int profileTop(double d, double edge) {
        double flat = craterRadius();
        double ground = edge * FLARE;
        double n = Mth.clamp((d - flat) / Math.max(ground - flat, 1.0), 0.0, 1.0);
        double remaining = Math.pow(0.5 + 0.5 * Math.cos(Math.PI * n), PROFILE_EXPONENT);
        return surfaceY + (int) Math.round(coneHeight * remaining);
    }

    @Override
    public void postProcess(
            WorldGenLevel level,
            StructureManager structureManager,
            ChunkGenerator generator,
            RandomSource random,
            BoundingBox box,
            ChunkPos chunkPos,
            BlockPos pivot) {
        int craterRadius = craterRadius();
        int rimY = surfaceY + coneHeight;
        int craterFloorY = rimY - 3;
        int skirt = skirtWidth(baseRadius);
        int outer = placementOuter(baseRadius);
        int sphereY = surfaceY - sphereDepth;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = Math.max(box.minX(), centerX - outer); x <= Math.min(box.maxX(), centerX + outer); x++) {
            for (int z = Math.max(box.minZ(), centerZ - outer); z <= Math.min(box.maxZ(), centerZ + outer); z++) {
                double d = horizontalDistance(x, z);
                RandomSource col = columnRandom(x, z);
                double edge = columnEdge(col);
                double groundEdge = edge * FLARE;
                if (d <= groundEdge) {
                    int colTop = Math.min(rimY, profileTop(d, edge) + col.nextInt(2));
                    int ground = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                    int bottom = Math.min(ground - 2, surfaceY - 2);
                    for (int y = Math.max(bottom, box.minY()); y <= Math.min(colTop, box.maxY()); y++) {
                        pos.set(x, y, z);
                        if (!level.getBlockState(pos).is(Blocks.BEDROCK)) {
                            level.setBlock(pos, cone.getState(random, pos), 2);
                        }
                    }
                    if (d <= craterRadius) {
                        clearCraterAbove(level, box, x, z, craterFloorY, rimY, pos);
                        for (int y = Math.max(craterFloorY - 2, box.minY());
                                y <= Math.min(craterFloorY, box.maxY());
                                y++) {
                            pos.set(x, y, z);
                            level.setBlock(pos, lava.getState(random, pos), 2);
                        }
                        if (craterFloorY >= box.minY() && craterFloorY <= box.maxY()) {
                            pos.set(x, craterFloorY, z);
                            level.scheduleTick(pos, Fluids.LAVA, 0);
                        }
                        int ventY = craterFloorY - 3;
                        if (ventY >= box.minY() && ventY <= box.maxY()) {
                            pos.set(x, ventY, z);
                            level.setBlock(pos, vent.getState(random, pos), 2);
                        }
                    } else if (d <= craterRadius + CRATER_RIM_BAND) {
                        int top = profileTop(d, edge);
                        for (int y = top - 1; y <= Math.min(top + 1, rimY); y++) {
                            pos.set(x, y, z);
                            if (!level.getBlockState(pos).isAir()) {
                                level.setBlock(pos, vent.getState(random, pos), 2);
                            }
                        }
                    }
                } else if (d <= outer) {
                    double p = 1.0 - (d - groundEdge) / (double) skirt;
                    if (col.nextDouble() < Math.min(ASH_CHANCE_CAP, p)) {
                        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                        if (top >= box.minY() && top <= box.maxY()) {
                            pos.set(x, top, z);
                            BlockState state = level.getBlockState(pos);
                            if (!state.isAir() && level.getFluidState(pos).isEmpty() && !state.is(Blocks.BEDROCK)) {
                                level.setBlock(pos, ash.getState(random, pos), 2);
                            }
                        }
                    }
                }
            }
        }

        placeLavaFlows(level, random, box, craterRadius, craterFloorY, rimY, pos);
        placeLavaSphere(level, random, box, sphereY, pos);
        placeConduit(level, random, box, sphereY, craterFloorY, pos);
    }

    private void placeLavaFlows(
            WorldGenLevel level,
            RandomSource random,
            BoundingBox box,
            int craterRadius,
            int craterFloorY,
            int rimY,
            BlockPos.MutableBlockPos pos) {
        int flows = 2 + baseRadius / 16;
        double maxD = baseRadius * FLARE * 0.95;
        for (int i = 0; i < flows; i++) {
            RandomSource flowRandom = RandomSource.create(shapeSeed ^ ((i + 1) * FLOW_SEED_MIX));
            double angle = flowRandom.nextDouble() * Math.PI * 2.0;
            for (double d = craterRadius - 1.0; d < maxD; d += FLOW_STEP) {
                angle += (flowRandom.nextDouble() - 0.5) * FLOW_WOBBLE;
                int x = centerX + (int) Math.round(Math.cos(angle) * d);
                int z = centerZ + (int) Math.round(Math.sin(angle) * d);
                boolean wide = d > baseRadius * 0.45;
                placeFlowColumn(level, random, box, x, z, d, craterRadius, craterFloorY, rimY, pos);
                if (wide) {
                    int px = (int) Math.round(-Math.sin(angle));
                    int pz = (int) Math.round(Math.cos(angle));
                    placeFlowColumn(level, random, box, x + px, z + pz, d, craterRadius, craterFloorY, rimY, pos);
                }
            }
        }
    }

    private void placeFlowColumn(
            WorldGenLevel level,
            RandomSource random,
            BoundingBox box,
            int x,
            int z,
            double d,
            int craterRadius,
            int craterFloorY,
            int rimY,
            BlockPos.MutableBlockPos pos) {
        if (x < box.minX() || x > box.maxX() || z < box.minZ() || z > box.maxZ()) {
            return;
        }
        if (d <= craterRadius + FLOW_CRATER_BAND) {
            clearCraterAbove(level, box, x, z, craterFloorY, rimY, pos);
            if (craterFloorY >= box.minY() && craterFloorY <= box.maxY()) {
                pos.set(x, craterFloorY, z);
                level.setBlock(pos, lava.getState(random, pos), 2);
                level.scheduleTick(pos, Fluids.LAVA, 0);
            }
            return;
        }
        RandomSource col = columnRandom(x, z);
        int top = profileTop(d, columnEdge(col));
        if (top < box.minY() || top > box.maxY()) {
            return;
        }
        pos.set(x, top, z);
        level.setBlock(pos, lava.getState(random, pos), 2);
        level.scheduleTick(pos, Fluids.LAVA, 0);
        if (top - 1 >= box.minY()) {
            pos.set(x, top - 1, z);
            BlockState below = level.getBlockState(pos);
            if (below.isAir() || below.canBeReplaced() || !below.getFluidState().isEmpty()) {
                level.setBlock(pos, cone.getState(random, pos), 2);
            }
        }
    }

    private void clearCraterAbove(
            WorldGenLevel level,
            BoundingBox box,
            int x,
            int z,
            int craterFloorY,
            int rimY,
            BlockPos.MutableBlockPos pos) {
        for (int y = craterFloorY + 1; y <= Math.min(rimY + 2, box.maxY()); y++) {
            pos.set(x, y, z);
            if (!level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    private void placeLavaSphere(
            WorldGenLevel level, RandomSource random, BoundingBox box, int sphereY, BlockPos.MutableBlockPos pos) {
        for (int x = Math.max(box.minX(), centerX - sphereRadius - 2);
                x <= Math.min(box.maxX(), centerX + sphereRadius + 2);
                x++) {
            for (int z = Math.max(box.minZ(), centerZ - sphereRadius - 2);
                    z <= Math.min(box.maxZ(), centerZ + sphereRadius + 2);
                    z++) {
                for (int dy = -sphereRadius - 2; dy <= sphereRadius + 2; dy++) {
                    int y = sphereY + dy;
                    if (y <= level.getMinBuildHeight() + 3 || y < box.minY() || y > box.maxY()) {
                        continue;
                    }
                    double dist = Math.sqrt((double) (x - centerX) * (x - centerX)
                            + (double) dy * dy
                            + (double) (z - centerZ) * (z - centerZ));
                    if (dist > sphereRadius + 1.5) {
                        continue;
                    }
                    pos.set(x, y, z);
                    if (level.getBlockState(pos).is(Blocks.BEDROCK)) {
                        continue;
                    }
                    level.setBlock(
                            pos, dist <= sphereRadius ? lava.getState(random, pos) : cone.getState(random, pos), 2);
                }
            }
        }
    }

    private void placeConduit(
            WorldGenLevel level,
            RandomSource random,
            BoundingBox box,
            int sphereY,
            int craterFloorY,
            BlockPos.MutableBlockPos pos) {
        for (int x = Math.max(box.minX(), centerX - 1); x <= Math.min(box.maxX(), centerX + 1); x++) {
            for (int z = Math.max(box.minZ(), centerZ - 1); z <= Math.min(box.maxZ(), centerZ + 1); z++) {
                for (int y = Math.max(sphereY, box.minY()); y < Math.min(craterFloorY - 2, box.maxY()); y++) {
                    pos.set(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (state.is(Blocks.BEDROCK)) {
                        continue;
                    }
                    if (x == centerX && z == centerZ) {
                        level.setBlock(pos, lava.getState(random, pos), 2);
                    } else if (state.isAir() || !state.getFluidState().isEmpty() || state.canBeReplaced()) {
                        level.setBlock(pos, cone.getState(random, pos), 2);
                    }
                }
            }
        }
    }
}
