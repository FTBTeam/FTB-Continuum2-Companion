package dev.ftb.mods.ftbcontinuum2companion.client.dino;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.dino.GallimimusEntity;
import net.minecraft.resources.ResourceLocation;

public class GallimimusModel extends DinoGeoModel<GallimimusEntity> {
    public GallimimusModel() {
        super(ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, "gallimimus"));
    }
}
