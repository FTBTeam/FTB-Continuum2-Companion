package dev.ftb.mods.ftbcontinuum2companion.augment;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AugmentMagnet {
    public static final double BASE_RANGE = 4.0;
    public static final double MAX_RANGE = 8.0;
    private static final double SPEED = 0.3;

    private AugmentMagnet() {}

    public static double range(ServerPlayer player) {
        return Math.min(MAX_RANGE, BASE_RANGE + AugmentAttributes.value(player, AugmentAttributes.MAGNET_RANGE));
    }

    public static void pull(ServerPlayer player) {
        if (player.isSpectator()) {
            return;
        }
        double range = range(player);
        Vec3 target = player.getEyePosition();
        AABB box = new AABB(target, target).inflate(range);
        for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, box, e -> !e.hasPickUpDelay())) {
            if (item.position().distanceToSqr(target) > range * range) {
                continue;
            }
            item.push(target.subtract(item.position()).normalize().scale(SPEED));
        }
    }
}
