package dev.ftb.mods.ftbcontinuum2companion.compat.mbtool;

import aztech.modern_industrialization.machines.multiblocks.MultiblockMachineBlockEntity;
import aztech.modern_industrialization.machines.multiblocks.ShapeMatcher;
import aztech.modern_industrialization.machines.multiblocks.ShapeTemplate;
import aztech.modern_industrialization.machines.multiblocks.SimpleMember;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class MbtoolControllerOrientation {
    private static final ThreadLocal<List<BlockPos>> PENDING = ThreadLocal.withInitial(ArrayList::new);
    private static final int MAX_PENDING = 64;

    private MbtoolControllerOrientation() {}

    public static void track(Level level, BlockPos pos) {
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof MultiblockMachineBlockEntity)) {
            return;
        }
        List<BlockPos> pending = PENDING.get();
        if (pending.size() < MAX_PENDING) {
            pending.add(pos.immutable());
        }
    }

    public static void flush(Level level) {
        List<BlockPos> pending = PENDING.get();
        if (pending.isEmpty()) {
            return;
        }
        List<BlockPos> work = new ArrayList<>(pending);
        pending.clear();
        for (BlockPos pos : work) {
            if (level.getBlockEntity(pos) instanceof MultiblockMachineBlockEntity controller) {
                orient(level, pos, controller);
            }
        }
    }

    private static void orient(Level level, BlockPos pos, MultiblockMachineBlockEntity controller) {
        Set<ShapeTemplate> templates = new LinkedHashSet<>();
        templates.add(controller.getActiveShape());
        templates.add(controller.getBigShape());
        templates.remove(null);

        Direction current = controller.orientation.facingDirection;
        Direction best = current;
        int bestScore = score(level, pos, current, templates);
        for (Direction candidate : Direction.Plane.HORIZONTAL) {
            if (candidate == current) {
                continue;
            }
            int score = score(level, pos, candidate, templates);
            if (score > bestScore) {
                best = candidate;
                bestScore = score;
            }
        }

        if (best != current) {
            controller.orientation.facingDirection = best;
            controller.unlink();
            controller.setChanged();
            controller.sync();
        }
    }

    private static int score(Level level, BlockPos controllerPos, Direction facing, Set<ShapeTemplate> templates) {
        int best = 0;
        for (ShapeTemplate template : templates) {
            int matches = 0;
            for (Map.Entry<BlockPos, SimpleMember> member : template.simpleMembers.entrySet()) {
                BlockPos worldPos = ShapeMatcher.toWorldPos(controllerPos, facing, member.getKey());
                BlockState state = level.getBlockState(worldPos);
                BlockEntity entity = level.getBlockEntity(worldPos);
                if (member.getValue().matchesState(state, entity)) {
                    matches++;
                }
            }
            best = Math.max(best, matches);
        }
        return best;
    }
}
