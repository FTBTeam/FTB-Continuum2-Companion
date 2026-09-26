package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

public class VolcanoStructure extends Structure {
    public static final MapCodec<VolcanoStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    settingsCodec(instance),
                    BlockStateProvider.CODEC.fieldOf("cone").forGetter(s -> s.cone),
                    BlockStateProvider.CODEC.fieldOf("ash").forGetter(s -> s.ash),
                    BlockStateProvider.CODEC.fieldOf("vent").forGetter(s -> s.vent),
                    BlockStateProvider.CODEC.fieldOf("lava").forGetter(s -> s.lava),
                    IntProvider.codec(8, 96).fieldOf("base_radius").forGetter(s -> s.baseRadius),
                    IntProvider.codec(12, 96).fieldOf("height").forGetter(s -> s.height),
                    IntProvider.codec(3, 16).fieldOf("lava_sphere_radius").forGetter(s -> s.lavaSphereRadius),
                    IntProvider.codec(16, 64).fieldOf("lava_sphere_depth").forGetter(s -> s.lavaSphereDepth))
            .apply(instance, VolcanoStructure::new));

    private static final int MIN_DEPTH_CLEARANCE = 24;
    private static final int MIN_SURFACE_Y = 50;

    private final BlockStateProvider cone;
    private final BlockStateProvider ash;
    private final BlockStateProvider vent;
    private final BlockStateProvider lava;
    private final IntProvider baseRadius;
    private final IntProvider height;
    private final IntProvider lavaSphereRadius;
    private final IntProvider lavaSphereDepth;

    public VolcanoStructure(
            Structure.StructureSettings settings,
            BlockStateProvider cone,
            BlockStateProvider ash,
            BlockStateProvider vent,
            BlockStateProvider lava,
            IntProvider baseRadius,
            IntProvider height,
            IntProvider lavaSphereRadius,
            IntProvider lavaSphereDepth) {
        super(settings);
        this.cone = cone;
        this.ash = ash;
        this.vent = vent;
        this.lava = lava;
        this.baseRadius = baseRadius;
        this.height = height;
        this.lavaSphereRadius = lavaSphereRadius;
        this.lavaSphereDepth = lavaSphereDepth;
    }

    @Override
    protected Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
        return onTopOfChunkCenter(context, Heightmap.Types.WORLD_SURFACE_WG, builder -> {
            int cx = context.chunkPos().getMiddleBlockX();
            int cz = context.chunkPos().getMiddleBlockZ();
            int surfaceY = context.chunkGenerator()
                            .getFirstOccupiedHeight(
                                    cx,
                                    cz,
                                    Heightmap.Types.WORLD_SURFACE_WG,
                                    context.heightAccessor(),
                                    context.randomState())
                    - 1;
            if (surfaceY <= context.heightAccessor().getMinBuildHeight() + MIN_DEPTH_CLEARANCE
                    || surfaceY < MIN_SURFACE_Y) {
                return;
            }
            WorldgenRandom random = context.random();
            builder.addPiece(new VolcanoPiece(
                    cx,
                    cz,
                    surfaceY,
                    baseRadius.sample(random),
                    height.sample(random),
                    lavaSphereRadius.sample(random),
                    lavaSphereDepth.sample(random),
                    random.nextLong(),
                    cone,
                    ash,
                    vent,
                    lava));
        });
    }

    @Override
    public StructureType<?> type() {
        return CompanionWorldgen.VOLCANO_STRUCTURE.get();
    }
}
