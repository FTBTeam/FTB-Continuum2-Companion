package dev.ftb.mods.ftbcontinuum2companion.virus;

import aztech.modern_industrialization.api.machine.holder.CrafterComponentHolder;
import dev.ftb.mods.ftbcontinuum2companion.drone.machine.MachineLeases;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.joml.Vector3f;

public final class MachineVirus {
    private static final DustParticleOptions SPORE = new DustParticleOptions(new Vector3f(0.3F, 1.0F, 0.35F), 0.8F);

    private MachineVirus() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(VirusSync::registerPayloads);
        NeoForge.EVENT_BUS.addListener(MachineVirus::onLevelTick);
        NeoForge.EVENT_BUS.addListener(MachineVirus::onLogin);
        NeoForge.EVENT_BUS.addListener(MachineVirus::onDimension);
        NeoForge.EVENT_BUS.addListener(VirusSync::onLevelTick);
        NeoForge.EVENT_BUS.addListener(VirusSync::onChunkWatch);
        NeoForge.EVENT_BUS.addListener(VirusSync::onServerStopped);
        VirusContent.init(modBus);
    }

    public static boolean isMachine(BlockEntity be) {
        return be instanceof CrafterComponentHolder && !be.isRemoved();
    }

    public static boolean infected(ServerLevel level, BlockPos pos) {
        return VirusData.get(level).infected.containsKey(pos.asLong());
    }

    public static boolean outbreak(MinecraftServer server, ServerPlayer player, UUID team, long teamPlaySeconds) {
        if (!VirusConfig.ENABLED.get()) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        VirusData global = VirusData.get(server.overworld());
        Long last = global.lastOutbreak.get(team);
        if (last != null && teamPlaySeconds - last < VirusConfig.COOLDOWN_MINUTES.get() * 60L) {
            return false;
        }
        List<BlockEntity> candidates = new ArrayList<>();
        int range = VirusConfig.SEARCH_RANGE.get();
        BlockPos center = player.blockPosition();
        VirusData data = VirusData.get(level);
        long now = level.getGameTime();
        for (int cx = (center.getX() - range) >> 4; cx <= (center.getX() + range) >> 4; cx++) {
            for (int cz = (center.getZ() - range) >> 4; cz <= (center.getZ() + range) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (isMachine(be)
                            && be.getBlockPos().distSqr(center) <= (double) range * range
                            && !data.infected.containsKey(be.getBlockPos().asLong())
                            && data.immune.getOrDefault(be.getBlockPos().asLong(), 0L) <= now) {
                        candidates.add(be);
                    }
                }
            }
        }
        if (candidates.isEmpty()) {
            return false;
        }
        BlockEntity first = candidates.get(player.getRandom().nextInt(candidates.size()));
        infect(level, first.getBlockPos());
        global.lastOutbreak.put(team, teamPlaySeconds);
        global.setDirty();
        Component line =
                Component.translatable("message.continuum2.virus.outbreak").withStyle(ChatFormatting.GREEN);
        for (ServerPlayer near : level.players()) {
            if (near.blockPosition().distSqr(first.getBlockPos()) <= 64 * 64) {
                near.sendSystemMessage(line);
            }
        }
        return true;
    }

    public static void infect(ServerLevel level, BlockPos pos) {
        VirusData data = VirusData.get(level);
        long now = level.getGameTime();
        data.infected.put(pos.asLong(), now + VirusConfig.DURATION_TICKS.get());
        data.nextSpread.put(pos.asLong(), now + VirusConfig.SPREAD_INTERVAL.get());
        data.setDirty();
        level.playSound(null, pos, SoundEvents.SCULK_CLICKING, SoundSource.BLOCKS, 1.0F, 0.6F);
        VirusSync.markDirty(level);
    }

    public static boolean cure(ServerLevel level, BlockPos pos) {
        VirusData data = VirusData.get(level);
        boolean was = data.infected.remove(pos.asLong()) != null;
        data.nextSpread.remove(pos.asLong());
        data.immune.put(pos.asLong(), level.getGameTime() + VirusConfig.IMMUNITY_TICKS.get());
        data.setDirty();
        VirusSync.markDirty(level);
        return was;
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 5 != 0) {
            return;
        }
        VirusData data = VirusData.get(level);
        if (data.infected.isEmpty() && data.immune.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        boolean changed = data.immune.values().removeIf(until -> until <= now);
        List<BlockPos> spreadFrom = new ArrayList<>();
        Iterator<Map.Entry<Long, Long>> it = data.infected.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Long, Long> e = it.next();
            BlockPos pos = BlockPos.of(e.getKey());
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(pos);
            if (e.getValue() <= now || !isMachine(be)) {
                it.remove();
                data.nextSpread.remove(e.getKey());
                if (isMachine(be)) {
                    data.immune.put(e.getKey(), now + VirusConfig.BURNOUT_IMMUNITY_TICKS.get());
                }
                changed = true;
                continue;
            }
            MachineLeases.renew(level, pos, MachineLeases.Kind.VIRUS, VirusConfig.SPEED_MULTIPLIER.get());
            if (level.getGameTime() % 40 == 0) {
                level.sendParticles(
                        SPORE, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 3, 0.35, 0.1, 0.35, 0.0);
            }
            if (data.nextSpread.getOrDefault(e.getKey(), 0L) <= now) {
                data.nextSpread.put(e.getKey(), now + VirusConfig.SPREAD_INTERVAL.get());
                if (level.getRandom().nextDouble() < VirusConfig.SPREAD_CHANCE.get()) {
                    spreadFrom.add(pos);
                }
            }
        }
        for (BlockPos from : spreadFrom) {
            BlockPos target = nearestClean(level, data, from, now);
            if (target != null) {
                infect(level, target);
                changed = false;
            }
        }
        if (changed) {
            data.setDirty();
            VirusSync.markDirty(level);
        }
    }

    private static BlockPos nearestClean(ServerLevel level, VirusData data, BlockPos from, long now) {
        int r = VirusConfig.SPREAD_RADIUS.get();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int cx = (from.getX() - r) >> 4; cx <= (from.getX() + r) >> 4; cx++) {
            for (int cz = (from.getZ() - r) >> 4; cz <= (from.getZ() + r) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                for (BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values()) {
                    BlockPos pos = be.getBlockPos();
                    double d = pos.distSqr(from);
                    if (d == 0 || d > (double) r * r || d >= bestDist || !isMachine(be)) {
                        continue;
                    }
                    if (data.infected.containsKey(pos.asLong()) || data.immune.getOrDefault(pos.asLong(), 0L) > now) {
                        continue;
                    }
                    best = pos;
                    bestDist = d;
                }
            }
        }
        return best;
    }

    public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack>
            debugCommands() {
        return net.minecraft.commands.Commands.literal("virus")
                .then(net.minecraft.commands.Commands.literal("infect")
                        .then(net.minecraft.commands.Commands.argument(
                                        "pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                .executes(ctx -> {
                                    BlockPos pos = net.minecraft.commands.arguments.coordinates.BlockPosArgument
                                            .getLoadedBlockPos(ctx, "pos");
                                    if (!isMachine(ctx.getSource().getLevel().getBlockEntity(pos))) {
                                        ctx.getSource()
                                                .sendFailure(Component.translatable(
                                                        "commands.continuum2.virus.not_machine", pos.toShortString()));
                                        return 0;
                                    }
                                    infect(ctx.getSource().getLevel(), pos);
                                    ctx.getSource()
                                            .sendSuccess(
                                                    () -> Component.translatable(
                                                            "commands.continuum2.virus.infected", pos.toShortString()),
                                                    true);
                                    return 1;
                                })))
                .then(net.minecraft.commands.Commands.literal("cure")
                        .then(net.minecraft.commands.Commands.argument(
                                        "pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                .executes(ctx -> {
                                    BlockPos pos = net.minecraft.commands.arguments.coordinates.BlockPosArgument
                                            .getLoadedBlockPos(ctx, "pos");
                                    cure(ctx.getSource().getLevel(), pos);
                                    ctx.getSource()
                                            .sendSuccess(
                                                    () -> Component.translatable(
                                                            "commands.continuum2.virus.cured", pos.toShortString()),
                                                    true);
                                    return 1;
                                })))
                .then(net.minecraft.commands.Commands.literal("outbreak")
                        .then(net.minecraft.commands.Commands.argument(
                                        "player", net.minecraft.commands.arguments.EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer player =
                                            net.minecraft.commands.arguments.EntityArgument.getPlayer(ctx, "player");
                                    VirusData global = VirusData.get(
                                            ctx.getSource().getServer().overworld());
                                    global.lastOutbreak.remove(player.getUUID());
                                    boolean started =
                                            outbreak(ctx.getSource().getServer(), player, player.getUUID(), 0L);
                                    ctx.getSource()
                                            .sendSuccess(
                                                    () -> Component.translatable(
                                                            started
                                                                    ? "commands.continuum2.virus.outbreak"
                                                                    : "commands.continuum2.virus.no_outbreak",
                                                            player.getDisplayName()),
                                                    true);
                                    return started ? 1 : 0;
                                })));
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            VirusSync.sendTo(player);
        }
    }

    private static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            VirusSync.sendTo(player);
        }
    }
}
