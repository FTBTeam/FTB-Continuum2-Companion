package dev.ftb.mods.ftbcontinuum2companion.client.dino;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

public abstract class DinoGeoModel<T extends GeoAnimatable> extends DefaultedEntityGeoModel<T> {
    protected DinoGeoModel(ResourceLocation assetSubpath) {
        super(assetSubpath, false);
    }
}
