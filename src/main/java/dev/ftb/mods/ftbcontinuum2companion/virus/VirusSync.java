package dev.ftb.mods.ftbcontinuum2companion.virus;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class VirusSync {
    private static volatile Map<Long, Long> clientInfected = Map.of();
    private static volatile Map<Long, Long> clientImmune = Map.of();
    private static volatile long clientBase;
    private static final Set<ResourceKey<Level>> DIRTY = new HashSet<>();
    private static final Set<UUID> RESEND = new HashSet<>();

    private VirusSync() {}

    static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(Payload.TYPE, Payload.STREAM_CODEC, VirusSync::receive);
    }

    static void markDirty(ServerLevel level) {
        DIRTY.add(level.dimension());
    }

    static void sendTo(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        VirusData data = VirusData.get(level);
        long now = level.getGameTime();
        ChunkTrackingView view = player.getChunkTrackingView();
        PacketDistributor.sendToPlayer(
                player, new Payload(entries(data.infected, now, view), entries(data.immune, now, view)));
    }

    static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        boolean dirty = DIRTY.remove(level.dimension());
        if (!dirty && RESEND.isEmpty()) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (RESEND.remove(player.getUUID()) || dirty) {
                sendTo(player);
            }
        }
    }

    static void onChunkWatch(ChunkWatchEvent.Watch event) {
        VirusData data = VirusData.get(event.getLevel());
        ChunkPos chunk = event.getPos();
        if (inChunk(data.infected, chunk) || inChunk(data.immune, chunk)) {
            RESEND.add(event.getPlayer().getUUID());
        }
    }

    static void onServerStopped(ServerStoppedEvent event) {
        DIRTY.clear();
        RESEND.clear();
    }

    private static boolean inChunk(Map<Long, Long> map, ChunkPos chunk) {
        for (long pos : map.keySet()) {
            if (BlockPos.getX(pos) >> 4 == chunk.x && BlockPos.getZ(pos) >> 4 == chunk.z) {
                return true;
            }
        }
        return false;
    }

    private static List<Entry> entries(Map<Long, Long> map, long now, ChunkTrackingView view) {
        List<Entry> out = new ArrayList<>();
        map.forEach((pos, until) -> {
            if (view.contains(BlockPos.getX(pos) >> 4, BlockPos.getZ(pos) >> 4)) {
                out.add(new Entry(BlockPos.of(pos), (int) Math.max(0, until - now)));
            }
        });
        return out;
    }

    private static void receive(Payload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            long base = context.player().level().getGameTime();
            Map<Long, Long> infected = new java.util.HashMap<>();
            Map<Long, Long> immune = new java.util.HashMap<>();
            for (Entry e : payload.infected()) {
                infected.put(e.pos().asLong(), base + e.ticksLeft());
            }
            for (Entry e : payload.immune()) {
                immune.put(e.pos().asLong(), base + e.ticksLeft());
            }
            clientBase = base;
            clientInfected = infected;
            clientImmune = immune;
        });
    }

    public static Map<Long, Long> clientInfected() {
        return clientInfected;
    }

    public static Map<Long, Long> clientImmune() {
        return clientImmune;
    }

    public record Entry(BlockPos pos, int ticksLeft) {
        static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Entry::pos, ByteBufCodecs.VAR_INT, Entry::ticksLeft, Entry::new);
    }

    public record Payload(List<Entry> infected, List<Entry> immune) implements CustomPacketPayload {
        static final Type<Payload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("continuum2", "virus"));
        static final StreamCodec<ByteBuf, Payload> STREAM_CODEC = StreamCodec.composite(
                Entry.STREAM_CODEC.apply(ByteBufCodecs.list()),
                Payload::infected,
                Entry.STREAM_CODEC.apply(ByteBufCodecs.list()),
                Payload::immune,
                Payload::new);

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }
}
