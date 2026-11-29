package dev.ftb.mods.ftbcontinuum2companion.virus;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class VirusSync {
    private static volatile Map<Long, Long> clientInfected = Map.of();
    private static volatile Map<Long, Long> clientImmune = Map.of();
    private static volatile long clientBase;

    private VirusSync() {}

    static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(Payload.TYPE, Payload.STREAM_CODEC, VirusSync::receive);
    }

    static void send(ServerLevel level, ServerPlayer only) {
        VirusData data = VirusData.get(level);
        long now = level.getGameTime();
        Payload payload = new Payload(entries(data.infected, now), entries(data.immune, now));
        if (only != null) {
            PacketDistributor.sendToPlayer(only, payload);
        } else {
            PacketDistributor.sendToPlayersInDimension(level, payload);
        }
    }

    private static List<Entry> entries(Map<Long, Long> map, long now) {
        List<Entry> out = new ArrayList<>();
        map.forEach((pos, until) -> out.add(new Entry(BlockPos.of(pos), (int) Math.max(0, until - now))));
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
