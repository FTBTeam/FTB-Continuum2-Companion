package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import java.util.ArrayDeque;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FluidSettleQueue {
    private static final Logger LOGGER = LoggerFactory.getLogger(FluidSettleQueue.class);

    private static final ArrayDeque<Pending> QUEUE = new ArrayDeque<>();
    private static boolean warnedFull;

    private record Pending(ServerLevel level, BlockPos pos) {}

    private FluidSettleQueue() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(FluidSettleQueue::onServerTick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            QUEUE.clear();
            warnedFull = false;
        });
    }

    public static boolean defer(ServerLevel level, BlockPos pos) {
        if (QUEUE.size() >= CompanionConfig.chunkFluidQueueLimit()) {
            if (!warnedFull) {
                warnedFull = true;
                LOGGER.warn(
                        "[worldgen] fluid settle queue reached its limit of {}; further fluid is settled inline, "
                                + "so chunk generation may stall rather than fall behind",
                        CompanionConfig.chunkFluidQueueLimit());
            }
            return false;
        }
        QUEUE.add(new Pending(level, pos.immutable()));
        return true;
    }

    public static int size() {
        return QUEUE.size();
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (QUEUE.isEmpty()) {
            warnedFull = false;
            return;
        }
        int budget = CompanionConfig.chunkFluidDrainPerTick();
        int drained = 0;
        int visits = Math.min(QUEUE.size(), budget * 4);
        while (drained < budget && visits-- > 0) {
            Pending pending = QUEUE.poll();
            ServerLevel level = pending.level();
            BlockPos pos = pending.pos();
            if (!level.isLoaded(pos)) {
                QUEUE.add(pending);
                continue;
            }
            drained++;
            FluidState state = level.getFluidState(pos);
            if (!state.isEmpty()) {
                state.tick(level, pos);
            }
        }
    }
}
