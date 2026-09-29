package dev.ftb.mods.ftbcontinuum2companion.timevault.era;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class EraSync {
    private static volatile List<Era> clientEras = List.of();

    private EraSync() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(EraSync::registerPayloads);
        NeoForge.EVENT_BUS.addListener(EraSync::onDatapackSync);
    }

    public static Optional<Era> eraOf(Level level) {
        return level.isClientSide() ? TimeVaultEras.eraFor(clientEras, level) : TimeVaultEras.eraFor(level);
    }

    public static Optional<Era> itemEra(ItemStack stack, Level level) {
        if (!level.isClientSide()) {
            return ItemEraResolver.resolve(stack);
        }
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        List<Era> eras = clientEras;
        return ItemEraResolver.bestTagged(eras, stack).or(() -> ItemEraResolver.fallback(eras));
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(Payload.TYPE, Payload.STREAM_CODEC, EraSync::receive);
    }

    private static void onDatapackSync(OnDatapackSyncEvent event) {
        Payload payload = new Payload(TimeVaultEras.all());
        event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
    }

    private static void receive(Payload payload, IPayloadContext context) {
        context.enqueueWork(() -> clientEras = List.copyOf(payload.eras()));
    }

    public record Payload(List<Era> eras) implements CustomPacketPayload {
        public static final Type<Payload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("continuum2", "eras"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC =
                ByteBufCodecs.fromCodec(Era.CODEC).apply(ByteBufCodecs.list()).map(Payload::new, Payload::eras);

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }
}
