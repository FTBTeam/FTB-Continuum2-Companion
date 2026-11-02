package dev.ftb.mods.ftbcontinuum2companion.augment;

import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.IndicatorDefinition;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeinDefinition;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeins;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;

public final class Surveyor {
    public static final int RANGE = 24;
    public static final int COOLDOWN = 600;
    private static final int VERTICAL = 16;
    private static final int MAX_MARKERS = 24;

    private Surveyor() {}

    public static void scan(ServerPlayer player, boolean periodic) {
        if (!AugmentCooldowns.tryUse(player, "surveyor", COOLDOWN)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Set<Block> indicators = indicatorBlocks(level);
        if (indicators.isEmpty()) {
            return;
        }
        BlockPos origin = player.blockPosition();
        List<BlockPos> found = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -RANGE; dx <= RANGE; dx++) {
            for (int dz = -RANGE; dz <= RANGE; dz++) {
                if (dx * dx + dz * dz > RANGE * RANGE) {
                    continue;
                }
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                if (!level.hasChunkAt(cursor.set(x, origin.getY(), z))) {
                    continue;
                }
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                if (Math.abs(surface - origin.getY()) > VERTICAL) {
                    continue;
                }
                for (int y = surface - 1; y >= surface - 2; y--) {
                    if (indicators.contains(
                            level.getBlockState(cursor.set(x, y, z)).getBlock())) {
                        found.add(cursor.immutable());
                        break;
                    }
                }
            }
        }
        if (found.isEmpty()) {
            if (!periodic) {
                player.displayClientMessage(Component.translatable("continuum2.augment.surveyor.none", RANGE), true);
            }
            return;
        }
        found.sort((a, b) -> Double.compare(a.distSqr(origin), b.distSqr(origin)));
        for (BlockPos pos : found.subList(0, Math.min(MAX_MARKERS, found.size()))) {
            level.sendParticles(
                    player,
                    ParticleTypes.HAPPY_VILLAGER,
                    true,
                    pos.getX() + 0.5,
                    pos.getY() + 1.2,
                    pos.getZ() + 0.5,
                    12,
                    0.25,
                    0.6,
                    0.25,
                    0.0);
        }
        BlockPos nearest = found.getFirst();
        int distance = (int) Math.round(Math.sqrt(nearest.distSqr(origin)));
        player.displayClientMessage(
                Component.translatable(
                        "continuum2.augment.surveyor.found",
                        found.size(),
                        distance,
                        Component.translatable("continuum2.direction." + direction(origin, nearest))),
                true);
    }

    private static Set<Block> indicatorBlocks(ServerLevel level) {
        Set<Block> blocks = new HashSet<>();
        Registry<OreVeinDefinition> registry =
                level.registryAccess().registry(OreVeins.REGISTRY_KEY).orElse(null);
        if (registry == null) {
            return blocks;
        }
        for (OreVeinDefinition definition : registry) {
            for (IndicatorDefinition indicator : definition.indicators()) {
                blocks.add(indicator.block());
            }
        }
        return blocks;
    }

    private static String direction(BlockPos from, BlockPos to) {
        double angle = Math.toDegrees(Math.atan2(to.getX() - from.getX(), from.getZ() - to.getZ()));
        int index = (int) Math.round(((angle % 360) + 360) % 360 / 45.0) % 8;
        return new String[] {"n", "ne", "e", "se", "s", "sw", "w", "nw"}[index];
    }
}
