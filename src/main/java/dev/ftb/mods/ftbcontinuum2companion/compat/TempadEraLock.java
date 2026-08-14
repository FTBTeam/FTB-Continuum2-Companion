package dev.ftb.mods.ftbcontinuum2companion.compat;

import earth.terrarium.tempad.api.event.TimedoorEvent;
import earth.terrarium.tempad.common.entity.TimedoorEntity;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import net.neoforged.neoforge.common.NeoForge;

public final class TempadEraLock {
    private static final String ERROR_KEY = "continuum2.tempad.era_mismatch";

    private TempadEraLock() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(TempadEraLock::onTimedoorOpen);
        NeoForge.EVENT_BUS.addListener(TempadEraLock::onTimedoorEnter);
    }

    private static void onTimedoorOpen(TimedoorEvent.Open event) {
        if (crossesEras(event.getEntity())) {
            event.fail(Component.translatable(ERROR_KEY));
        }
    }

    private static void onTimedoorEnter(TimedoorEvent.Enter event) {
        if (!crossesEras(event.getEntity())) {
            return;
        }
        event.setCanceled(true);
        if (event.getTeleportee() instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable(ERROR_KEY), true);
        }
    }

    private static boolean crossesEras(TimedoorEntity door) {
        Level level = door.level();
        if (level.isClientSide()) {
            return false;
        }
        return EraChecks.crossesEras(level, door.getTargetDimension());
    }
}
