package dev.ftb.mods.ftbcontinuum2companion.compat;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;

public final class GoldenChickenBreeding {
    private static final ResourceLocation GOLDEN_CHICKEN =
            ResourceLocation.fromNamespaceAndPath("irregular_implements", "golden_chicken");

    private GoldenChickenBreeding() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(BabyEntitySpawnEvent.class, GoldenChickenBreeding::onBabySpawn);
    }

    private static void onBabySpawn(BabyEntitySpawnEvent event) {
        Mob parent = event.getParentA();
        if (parent.level().isClientSide()
                || event.getChild() == null
                || !GOLDEN_CHICKEN.equals(
                        BuiltInRegistries.ENTITY_TYPE.getKey(event.getChild().getType()))) {
            return;
        }
        if (parent.getRandom().nextDouble() < CompanionConfig.goldenChickenBreedChance()) {
            return;
        }
        event.setChild(EntityType.CHICKEN.create(parent.level()));
    }
}
