package dev.ftb.mods.ftbcontinuum2companion.augment;

import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

public final class AugmentTargets {
    private AugmentTargets() {}

    public static boolean isHostile(ServerPlayer player, LivingEntity entity) {
        if (entity == player || !entity.isAlive() || entity.isSpectator() || entity instanceof Player) {
            return false;
        }
        if (player.isAlliedTo(entity)) {
            return false;
        }
        if (entity instanceof OwnableEntity ownable) {
            UUID owner = ownable.getOwnerUUID();
            if (owner != null && isAlly(player, owner)) {
                return false;
            }
        }
        return entity instanceof Enemy || (entity instanceof Mob mob && mob.getTarget() == player);
    }

    public static boolean isAlly(ServerPlayer player, UUID other) {
        if (player.getUUID().equals(other)) {
            return true;
        }
        return FTBTeamsAPI.api().isManagerLoaded()
                && FTBTeamsAPI.api().getManager().arePlayersInSameTeam(player.getUUID(), other);
    }
}
