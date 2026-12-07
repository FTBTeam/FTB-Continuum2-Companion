package dev.ftb.mods.ftbcontinuum2companion.incursion.variant;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

final class OreMiningGoal extends Goal {
    private static final Map<ResourceKey<Level>, Map<Long, Integer>> RESERVED = new HashMap<>();
    private static final Set<Integer> BUSY = new HashSet<>();
    private static final double REACH = 4.0;

    private final TemporalVariant variant;
    private BlockPos ore;
    private BlockPos digging;
    private int progress;
    private int scanCooldown;
    private int stuck;
    private int repath;
    private Vec3 lastPos = Vec3.ZERO;

    OreMiningGoal(TemporalVariant variant) {
        this.variant = variant;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    static void forget(TemporalVariant variant) {
        BUSY.remove(variant.getId());
        Map<Long, Integer> map = RESERVED.get(variant.level().dimension());
        if (map != null) {
            map.values().removeIf(id -> id == variant.getId());
        }
    }

    static boolean busy(TemporalVariant variant) {
        return BUSY.contains(variant.getId());
    }

    @Override
    public boolean canUse() {
        if (variant.provoked()
                || !TemporalVariant.canMine(variant)
                || !(variant.level() instanceof ServerLevel level)) {
            return false;
        }
        if (--scanCooldown > 0) {
            return false;
        }
        scanCooldown = 60 + variant.getRandom().nextInt(40);
        ore = nearestOre(level, variant.blockPosition(), VariantConfig.ORE_RANGE.get(), variant.getId());
        return ore != null;
    }

    @Override
    public boolean canContinueToUse() {
        return ore != null
                && !variant.provoked()
                && variant.level() instanceof ServerLevel level
                && isOre(level.getBlockState(ore))
                && TemporalVariant.breakable(level, ore);
    }

    @Override
    public void start() {
        reserve(ore);
        BUSY.add(variant.getId());
        variant.setTarget(null);
        variant.hold(TemporalVariant.jackhammer());
        progress = 0;
        stuck = 0;
        digging = null;
    }

    @Override
    public void stop() {
        if (variant.level() instanceof ServerLevel level) {
            if (digging != null) {
                level.destroyBlockProgress(variant.getId(), digging, -1);
            }
            release(level, ore);
        }
        BUSY.remove(variant.getId());
        ore = null;
        digging = null;
        variant.getNavigation().stop();
        variant.hold(TemporalVariant.rifle());
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (!(variant.level() instanceof ServerLevel level) || ore == null) {
            return;
        }
        variant.hold(TemporalVariant.jackhammer());
        Vec3 center = Vec3.atCenterOf(ore);
        if (variant.getEyePosition().distanceTo(center) <= REACH) {
            variant.getNavigation().stop();
            variant.getLookControl().setLookAt(center.x, center.y, center.z);
            if (work(level, ore)) {
                release(level, ore);
                ore = null;
            }
            return;
        }
        if (digging != null) {
            variant.getLookControl().setLookAt(Vec3.atCenterOf(digging));
            if (work(level, digging)) {
                digging = null;
                stuck = 0;
            }
            return;
        }
        if (--repath <= 0) {
            repath = 20;
            variant.getNavigation().moveTo(ore.getX() + 0.5, ore.getY(), ore.getZ() + 0.5, 1.0);
        }
        if (variant.position().distanceToSqr(lastPos) < 0.01) {
            stuck++;
        } else {
            stuck = 0;
        }
        lastPos = variant.position();
        if (stuck > 30) {
            BlockPos next = nextDig(level);
            if (next == null) {
                release(level, ore);
                ore = null;
            } else {
                digging = next;
                progress = 0;
            }
        }
    }

    private boolean work(ServerLevel level, BlockPos pos) {
        if (!TemporalVariant.breakable(level, pos)) {
            return true;
        }
        BlockState state = level.getBlockState(pos);
        int needed = Math.max(8, (int) (state.getDestroySpeed(level, pos) * 12));
        progress++;
        if (progress % 5 == 0) {
            variant.swing(InteractionHand.MAIN_HAND);
        }
        level.destroyBlockProgress(variant.getId(), pos, Math.min(9, progress * 10 / needed));
        if (progress < needed) {
            return false;
        }
        level.destroyBlockProgress(variant.getId(), pos, -1);
        level.destroyBlock(pos, false, variant);
        progress = 0;
        return true;
    }

    private BlockPos nextDig(ServerLevel level) {
        BlockPos feet = variant.blockPosition();
        int dx = ore.getX() - feet.getX();
        int dy = ore.getY() - feet.getY();
        int dz = ore.getZ() - feet.getZ();
        Direction dir;
        if (Math.abs(dy) > Math.max(Math.abs(dx), Math.abs(dz))) {
            dir = dy > 0 ? Direction.UP : Direction.DOWN;
        } else if (Math.abs(dx) >= Math.abs(dz)) {
            dir = dx > 0 ? Direction.EAST : Direction.WEST;
        } else {
            dir = dz > 0 ? Direction.SOUTH : Direction.NORTH;
        }
        BlockPos[] order = dir == Direction.UP
                ? new BlockPos[] {feet.above(2)}
                : dir == Direction.DOWN
                        ? new BlockPos[] {feet.below()}
                        : new BlockPos[] {feet.relative(dir).above(), feet.relative(dir)};
        for (BlockPos pos : order) {
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return TemporalVariant.breakable(level, pos) ? pos.immutable() : null;
            }
        }
        return null;
    }

    static boolean isOre(BlockState state) {
        return state.is(Tags.Blocks.ORES);
    }

    private void reserve(BlockPos pos) {
        RESERVED.computeIfAbsent(variant.level().dimension(), k -> new HashMap<>())
                .put(pos.asLong(), variant.getId());
    }

    private void release(ServerLevel level, BlockPos pos) {
        if (pos == null) {
            return;
        }
        Map<Long, Integer> map = RESERVED.get(level.dimension());
        if (map != null && Integer.valueOf(variant.getId()).equals(map.get(pos.asLong()))) {
            map.remove(pos.asLong());
        }
    }

    static BlockPos nearestOre(ServerLevel level, BlockPos origin, int range, int self) {
        Map<Long, Integer> reserved = RESERVED.getOrDefault(level.dimension(), Map.of());
        BlockPos best = null;
        double bestDist = (double) range * range;
        int minSection = level.getMinSection();
        for (int cx = (origin.getX() - range) >> 4; cx <= (origin.getX() + range) >> 4; cx++) {
            for (int cz = (origin.getZ() - range) >> 4; cz <= (origin.getZ() + range) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(cx, cz);
                LevelChunkSection[] sections = chunk.getSections();
                for (int sy = (origin.getY() - range) >> 4; sy <= (origin.getY() + range) >> 4; sy++) {
                    int index = sy - minSection;
                    if (index < 0 || index >= sections.length) {
                        continue;
                    }
                    LevelChunkSection section = sections[index];
                    if (section.hasOnlyAir() || !section.maybeHas(OreMiningGoal::isOre)) {
                        continue;
                    }
                    for (int y = 0; y < 16; y++) {
                        for (int z = 0; z < 16; z++) {
                            for (int x = 0; x < 16; x++) {
                                if (!isOre(section.getBlockState(x, y, z))) {
                                    continue;
                                }
                                BlockPos pos = new BlockPos(
                                        SectionPos.sectionToBlockCoord(cx) + x,
                                        SectionPos.sectionToBlockCoord(sy) + y,
                                        SectionPos.sectionToBlockCoord(cz) + z);
                                double d = pos.distSqr(origin);
                                if (d >= bestDist) {
                                    continue;
                                }
                                Integer holder = reserved.get(pos.asLong());
                                if (holder != null && holder != self) {
                                    continue;
                                }
                                if (!TemporalVariant.breakable(level, pos)) {
                                    continue;
                                }
                                best = pos;
                                bestDist = d;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }
}
