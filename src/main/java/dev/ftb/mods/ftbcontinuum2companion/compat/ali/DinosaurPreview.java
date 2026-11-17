package dev.ftb.mods.ftbcontinuum2companion.compat.ali;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import willatendo.fossilslegacy.server.entity.entities.Dinosaur;
import willatendo.fossilslegacy.server.registry.FARegistries;

final class DinosaurPreview {
    static List<Entity> create(EntityType<?> type, Level level) {
        Entity entity = type.create(level);
        if (entity == null) return List.of();
        entity.moveTo(0, 0, 0);
        entity.setYRot(0);
        entity.setXRot(0);
        if (entity instanceof Dinosaur dinosaur) {
            level.registryAccess()
                    .registryOrThrow(FARegistries.COAT_TYPES)
                    .getTag(dinosaur.getCoatTypes())
                    .flatMap(coats -> coats.stream().findFirst())
                    .ifPresent(dinosaur::setCoatType);
            dinosaur.setGrowthStage(dinosaur.getMaxGrowthStage());
            dinosaur.refreshDimensions();
        }
        return List.of(entity);
    }

    private DinosaurPreview() {}
}
