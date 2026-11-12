package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import com.mojang.logging.LogUtils;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRails.Kind;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRails.RailCell;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

public final class LostCityParkedTrains {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FOLDER = "parked_train/";
    private static final int[] ROWS = {5, 9, 7};
    private static final int MAX_EXAMINED_PER_TICK = 64;
    private static final long SALT = 0x5DEECE66DL;
    private static final Map<ResourceKey<Level>, LongLinkedOpenHashSet> QUEUE = new HashMap<>();

    private LostCityParkedTrains() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(LostCityParkedTrains::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(LostCityParkedTrains::onServerTick);
        NeoForge.EVENT_BUS.addListener(LostCityParkedTrains::onServerStopped);
    }

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) {
            synchronized (QUEUE) {
                QUEUE.computeIfAbsent(level.dimension(), k -> new LongLinkedOpenHashSet())
                        .add(chunk.getPos().toLong());
            }
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        synchronized (QUEUE) {
            QUEUE.clear();
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            LongLinkedOpenHashSet queue;
            synchronized (QUEUE) {
                queue = QUEUE.get(level.dimension());
            }
            if (queue == null) {
                continue;
            }
            if (!LostCityRails.isLostCityLevel(level)) {
                synchronized (QUEUE) {
                    QUEUE.remove(level.dimension());
                }
                continue;
            }
            for (int examined = 0; examined < MAX_EXAMINED_PER_TICK; examined++) {
                long key;
                synchronized (QUEUE) {
                    if (queue.isEmpty()) {
                        break;
                    }
                    key = queue.removeFirstLong();
                }
                visit(level, key);
            }
        }
    }

    private static double chance(Kind kind) {
        return switch (kind) {
            case STATION_UNDERGROUND, STATION_EXTENSION_UNDERGROUND -> CompanionConfig.parkedTrainStationChance();
            case HORIZONTAL -> CompanionConfig.parkedTrainTunnelChance();
            default -> 0;
        };
    }

    private static RandomSource random(ServerLevel level, int cx, int cz) {
        long seed = level.getSeed() ^ SALT;
        seed ^= cx * 0x9E3779B97F4A7C15L;
        seed ^= cz * 0xC2B2AE3D27D4EB4FL;
        return RandomSource.create(seed);
    }

    private static void visit(ServerLevel level, long key) {
        int cx = ChunkPos.getX(key);
        int cz = ChunkPos.getZ(key);
        LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null) {
            return;
        }
        Optional<RailCell> found = LostCityRails.cell(level, cx, cz);
        if (found.isEmpty()) {
            return;
        }
        RailCell cell = found.get();
        double chance = chance(cell.kind());
        if (chance > 0
                && LostCityRailSites.plan(level, cx, cz)
                        .map(site -> !site.curves().isEmpty())
                        .orElse(false)) {
            return;
        }
        if (chance <= 0) {
            return;
        }
        RandomSource random = random(level, cx, cz);
        if (random.nextDouble() >= chance) {
            return;
        }
        LostCityTrackLinks links = LostCityTrackLinks.get(level);
        if (links.trainChecked(key)) {
            return;
        }
        links.markTrainChecked(key);
        List<ResourceLocation> templates = templates(level);
        if (templates.isEmpty()) {
            return;
        }
        ResourceLocation id = templates.get(random.nextInt(templates.size()));
        Optional<StructureTemplate> template = level.getStructureManager().get(id);
        if (template.isEmpty()) {
            return;
        }
        Vec3i size = template.get().getSize();
        int y = cell.trackY();
        for (int row : ROWS) {
            if (straight(chunk, cx, cz, y, row) && clear(chunk, cx, cz, y, row, size)) {
                BlockPos origin = new BlockPos(cx << 4, y + 1, (cz << 4) + row - size.getZ() / 2);
                template.get()
                        .placeInWorld(
                                level, origin, origin, new StructurePlaceSettings(), random, Block.UPDATE_CLIENTS);
                int glued = glue(level, origin, size);
                LOGGER.info(
                        "Parked train {} at {} {} {} in a {} chunk, {} carriage(s) glued",
                        id,
                        origin.getX(),
                        origin.getY(),
                        origin.getZ(),
                        cell.kind(),
                        glued);
                return;
            }
        }
    }

    private static List<ResourceLocation> templates(ServerLevel level) {
        return level.getStructureManager()
                .listTemplates()
                .filter(id -> id.getPath().startsWith(FOLDER))
                .sorted(Comparator.comparing(ResourceLocation::toString))
                .toList();
    }

    private static boolean straight(LevelChunk chunk, int cx, int cz, int y, int row) {
        for (int x = 0; x < 16; x++) {
            BlockState state = chunk.getBlockState(new BlockPos((cx << 4) + x, y, (cz << 4) + row));
            if (!state.is(LostCityRailSites.TRACKS) || !"xo".equals(shape(state))) {
                return false;
            }
        }
        return true;
    }

    private static String shape(BlockState state) {
        for (var property : state.getProperties()) {
            if (property.getName().equals("shape")) {
                return state.getValue(property).toString().toLowerCase();
            }
        }
        return "";
    }

    private static boolean clear(LevelChunk chunk, int cx, int cz, int y, int row, Vec3i size) {
        if (size.getX() > 16) {
            return false;
        }
        int z0 = (cz << 4) + row - size.getZ() / 2;
        for (int x = 0; x < size.getX(); x++) {
            for (int dy = 1; dy <= size.getY(); dy++) {
                for (int dz = 0; dz < size.getZ(); dz++) {
                    if (!chunk.getBlockState(new BlockPos((cx << 4) + x, y + dy, z0 + dz))
                            .isAir()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static int glue(ServerLevel level, BlockPos origin, Vec3i size) {
        Set<BlockPos> seen = new HashSet<>();
        List<AABB> boxes = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(size).offset(-1, -1, -1))) {
            BlockPos start = pos.immutable();
            if (seen.contains(start) || level.getBlockState(start).isAir()) {
                continue;
            }
            BlockPos min = start;
            BlockPos max = start;
            ArrayDeque<BlockPos> open = new ArrayDeque<>();
            open.add(start);
            seen.add(start);
            while (!open.isEmpty()) {
                BlockPos at = open.poll();
                min = BlockPos.min(min, at);
                max = BlockPos.max(max, at);
                for (Direction direction : Direction.values()) {
                    BlockPos next = at.relative(direction);
                    if (inside(next, origin, size)
                            && !seen.contains(next)
                            && !level.getBlockState(next).isAir()) {
                        seen.add(next);
                        open.add(next);
                    }
                }
            }
            boxes.add(SuperGlueEntity.span(min, max));
        }
        for (AABB box : boxes) {
            level.addFreshEntity(new SuperGlueEntity(level, box));
        }
        return boxes.size();
    }

    private static boolean inside(BlockPos pos, BlockPos origin, Vec3i size) {
        return pos.getX() >= origin.getX()
                && pos.getY() >= origin.getY()
                && pos.getZ() >= origin.getZ()
                && pos.getX() < origin.getX() + size.getX()
                && pos.getY() < origin.getY() + size.getY()
                && pos.getZ() < origin.getZ() + size.getZ();
    }
}
