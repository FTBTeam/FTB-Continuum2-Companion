package dev.ftb.mods.ftbcontinuum2companion.augment;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class AugmentNetwork {
    public static final int DOUBLE_JUMP = 0;
    public static final int AIR_DASH = 1;

    private AugmentNetwork() {}

    public record Action(int action) implements CustomPacketPayload {
        public static final Type<Action> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("continuum2", "augment_action"));
        public static final StreamCodec<ByteBuf, Action> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.map(Action::new, Action::action);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToServer(Action.TYPE, Action.STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                switch (payload.action()) {
                    case DOUBLE_JUMP -> AugmentMovement.onDoubleJump(player);
                    case AIR_DASH -> AugmentMovement.onAirDash(player);
                    default -> {}
                }
            }
        });
    }
}
