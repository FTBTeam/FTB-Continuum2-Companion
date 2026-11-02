package dev.ftb.mods.ftbcontinuum2companion.compat;

import dev.ftb.mods.ftbcontinuum2companion.augment.AugmentAttributes;
import io.redspace.irons_artifice.api.ComposeShotEvent;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.data.ValueModifier;
import io.redspace.irons_artifice.gun.ShotProfile;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;

public final class IronsArtificeAugments {
    private static final double STABILITY_CAP = 0.4;
    private static final double RELOAD_CAP = 0.5;

    private IronsArtificeAugments() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ComposeShotEvent.class, IronsArtificeAugments::onCompose);
    }

    private static void onCompose(ComposeShotEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        ShotProfile profile = event.getShotProfile();
        double stability =
                Math.min(STABILITY_CAP, AugmentAttributes.value(player, AugmentAttributes.FIREARM_STABILITY));
        if (stability > 0) {
            profile.modifyValue(
                    ShotComponents.SPREAD,
                    new ValueModifier(
                            -stability, ValueModifier.Operation.MULTIPLY_TOTAL, ValueModifier.Type.BENEFICIAL));
            profile.modifyValue(
                    ShotComponents.CAMERA_RECOIL_MULTIPLIER,
                    new ValueModifier(
                            -stability, ValueModifier.Operation.MULTIPLY_TOTAL, ValueModifier.Type.BENEFICIAL));
        }
        double reload = Math.min(RELOAD_CAP, AugmentAttributes.value(player, AugmentAttributes.FIREARM_RELOAD));
        if (reload > 0) {
            profile.modifyValue(
                    ShotComponents.RELOAD_SPEED_MULTIPLIER,
                    new ValueModifier(reload, ValueModifier.Operation.MULTIPLY_TOTAL, ValueModifier.Type.BENEFICIAL));
        }
    }
}
