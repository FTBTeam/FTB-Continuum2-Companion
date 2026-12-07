package dev.ftb.mods.ftbcontinuum2companion.dino;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

public final class GallimimusRiderFalls {
    private GallimimusRiderFalls() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(GallimimusRiderFalls::onFall);
    }

    private static void onFall(LivingFallEvent event) {
        LivingEntity rider = event.getEntity();
        if (!(rider.getVehicle() instanceof GallimimusEntity mount)) {
            return;
        }
        double extra = mount.getAttributeValue(Attributes.SAFE_FALL_DISTANCE)
                - rider.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
        if (extra > 0) {
            event.setDistance((float) Math.max(0.0, event.getDistance() - extra));
        }
    }
}
