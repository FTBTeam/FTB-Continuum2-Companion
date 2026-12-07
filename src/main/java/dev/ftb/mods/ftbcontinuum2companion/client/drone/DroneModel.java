package dev.ftb.mods.ftbcontinuum2companion.client.drone;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.drone.AbstractDrone;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

public class DroneModel<T extends AbstractDrone> extends DefaultedEntityGeoModel<T> {
    private final ResourceLocation hostileTexture;
    private final ResourceLocation helperTexture;
    private final List<String> hiddenOnHostile;
    private final List<String> hiddenOnHelper;

    public DroneModel(String name, List<String> hiddenOnHostile, List<String> hiddenOnHelper) {
        super(ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, name), false);
        this.hostileTexture = ResourceLocation.fromNamespaceAndPath(
                CompanionRegistries.NAMESPACE, "textures/entity/" + name + ".png");
        this.helperTexture = ResourceLocation.fromNamespaceAndPath(
                CompanionRegistries.NAMESPACE, "textures/entity/" + name + "_helper.png");
        this.hiddenOnHostile = hiddenOnHostile;
        this.hiddenOnHelper = hiddenOnHelper;
    }

    @Override
    public ResourceLocation getTextureResource(T animatable) {
        return animatable.isHacked() ? helperTexture : hostileTexture;
    }

    @Override
    public void setCustomAnimations(T animatable, long instanceId, AnimationState<T> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);
        boolean helper = animatable.isHacked();
        for (String bone : hiddenOnHostile) {
            getBone(bone).ifPresent(b -> b.setHidden(!helper));
        }
        for (String bone : hiddenOnHelper) {
            getBone(bone).ifPresent(b -> b.setHidden(helper));
        }
    }
}
