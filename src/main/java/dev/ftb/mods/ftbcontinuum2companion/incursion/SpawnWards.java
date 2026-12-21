package dev.ftb.mods.ftbcontinuum2companion.incursion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

public final class SpawnWards {
    private SpawnWards() {}

    public static boolean warded(ServerLevel level, BlockPos pos) {
        MobSpawnEvent.SpawnPlacementCheck placement = new MobSpawnEvent.SpawnPlacementCheck(
                EntityType.ZOMBIE, level, MobSpawnType.NATURAL, pos, level.getRandom(), true);
        NeoForge.EVENT_BUS.post(placement);
        if (placement.getResult() == MobSpawnEvent.SpawnPlacementCheck.Result.FAIL) {
            return true;
        }
        Zombie probe = EntityType.ZOMBIE.create(level);
        if (probe == null) {
            return false;
        }
        try {
            double x = pos.getX() + 0.5;
            double y = pos.getY();
            double z = pos.getZ() + 0.5;
            probe.moveTo(x, y, z, 0.0F, 0.0F);
            MobSpawnEvent.PositionCheck position =
                    new MobSpawnEvent.PositionCheck(probe, level, MobSpawnType.NATURAL, null);
            NeoForge.EVENT_BUS.post(position);
            if (position.getResult() == MobSpawnEvent.PositionCheck.Result.FAIL) {
                return true;
            }
            FinalizeSpawnEvent finalize = new FinalizeSpawnEvent(
                    probe, level, x, y, z, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null, null);
            NeoForge.EVENT_BUS.post(finalize);
            return finalize.isSpawnCancelled();
        } finally {
            probe.discard();
        }
    }
}
