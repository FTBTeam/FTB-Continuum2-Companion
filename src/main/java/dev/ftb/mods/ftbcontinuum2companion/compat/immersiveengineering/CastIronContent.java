package dev.ftb.mods.ftbcontinuum2companion.compat.immersiveengineering;

import net.neoforged.bus.api.IEventBus;

/**
 * Single entry point for the Immersive Engineering compat content, so the classes that touch IE are
 * only ever loaded behind a {@code ModList.isLoaded("immersiveengineering")} check.
 */
public final class CastIronContent {
    private CastIronContent() {
    }

    public static void init(IEventBus modBus) {
        CastIronDecoration.init(modBus);
        CastIronShelf.init(modBus);
    }
}
