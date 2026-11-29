package dev.ftb.mods.ftbcontinuum2companion.incursion;

import earth.terrarium.tempad.api.event.TimedoorEvent;
import earth.terrarium.tempad.common.entity.TimedoorEntity;
import earth.terrarium.tempad.common.registries.ModEntities;
import earth.terrarium.tempad.common.registries.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

final class TempadDoors {
    private TempadDoors() {}

    static void init() {
        NeoForge.EVENT_BUS.addListener(TempadDoors::onEnter);
    }

    static Entity open(ServerLevel level, Vec3 pos, float yaw) {
        TimedoorEntity door = new TimedoorEntity(ModEntities.INSTANCE.getTimedoor(), level);
        door.moveTo(pos.x, pos.y, pos.z, yaw, 0.0F);
        door.setTargetDimension(level.dimension());
        door.setTargetPos(pos);
        door.setTargetAngle(yaw);
        door.addTag(TemporalPatrols.TAG);
        level.addFreshEntity(door);
        level.playSound(
                null, pos.x, pos.y, pos.z, ModSounds.INSTANCE.getTimedoorOpen(), SoundSource.HOSTILE, 1.0F, 1.0F);
        return door;
    }

    private static void onEnter(TimedoorEvent.Enter event) {
        if (event.getEntity().getTags().contains(TemporalPatrols.TAG)) {
            event.setCanceled(true);
        }
    }
}
