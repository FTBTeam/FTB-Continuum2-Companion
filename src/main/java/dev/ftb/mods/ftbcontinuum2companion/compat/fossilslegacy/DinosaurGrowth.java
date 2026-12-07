package dev.ftb.mods.ftbcontinuum2companion.compat.fossilslegacy;

import net.minecraft.world.entity.Entity;
import willatendo.fossilslegacy.server.entity.entities.Dinosaur;

public final class DinosaurGrowth {
    public static void growUp(Entity entity) {
        if (entity instanceof Dinosaur dinosaur) {
            dinosaur.setGrowthStage(dinosaur.getMaxGrowthStage());
        }
    }

    private DinosaurGrowth() {}
}
