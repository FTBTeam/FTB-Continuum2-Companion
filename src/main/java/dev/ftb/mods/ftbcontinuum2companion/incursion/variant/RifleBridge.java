package dev.ftb.mods.ftbcontinuum2companion.incursion.variant;

import com.breakinblocks.nautec.content.items.AtlanteanRifleItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

final class RifleBridge {
    private RifleBridge() {}

    static void fire(ServerLevel level, LivingEntity shooter, float damage) {
        AtlanteanRifleItem.fire(level, shooter, damage);
    }
}
