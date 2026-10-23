package dev.ftb.mods.ftbcontinuum2companion.client.dino;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * Head tracking stays off. GeckoLib's assigns the head bone outright, wiping the bind pose that
 * cancels the neck's angle, and a yaw laid on a bone the rig has already pitched swings the head
 * around a cone instead of turning it. These animals look where their animation looks.
 */
public abstract class DinoGeoModel<T extends GeoAnimatable> extends DefaultedEntityGeoModel<T> {
    protected DinoGeoModel(ResourceLocation assetSubpath) {
        super(assetSubpath, false);
    }
}
