package dev.ftb.mods.ftbcontinuum2companion.compat.immersiveengineering;

import blusunrize.immersiveengineering.client.IEDefaultColourHandlers;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

public final class CastIronDecorationClient {
    private CastIronDecorationClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(CastIronDecorationClient::registerBlockColours);
    }

    private static void registerBlockColours(RegisterColorHandlersEvent.Block event) {
        // IE only wires up the blocks in its own registry, so the catwalk dye tint needs registering.
        event.register(IEDefaultColourHandlers.INSTANCE,
            CastIronDecoration.CATWALK.get(), CastIronDecoration.CATWALK_STAIRS.get());
    }
}
