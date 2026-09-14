package dev.ftb.mods.ftbcontinuum2companion.compat;

import dev.architectury.event.EventResult;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;

import top.theillusivec4.champions.api.champion.Champion;
import top.theillusivec4.champions.api.champion.ChampionTier;
import top.theillusivec4.champions.api.event.ChampionEvents;

public final class ChampionsSpawnFilter {
    private static final TagKey<EntityType<?>> ALLOW_CHAMPIONS = TagKey.create(Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("champions", "allow_champions"));

    private ChampionsSpawnFilter() {
    }

    public static void init() {
        ChampionEvents.SPAWN.register(ChampionsSpawnFilter::onSpawn);
    }

    private static EventResult onSpawn(Champion champion, ChampionTier tier, ChampionEvents.SpawnContext ctx) {
        return isHostile(champion.entity()) ? EventResult.pass() : EventResult.interruptFalse();
    }

    private static boolean isHostile(LivingEntity entity) {
        EntityType<?> type = entity.getType();
        return entity instanceof Enemy || type.getCategory() == MobCategory.MONSTER || type.is(ALLOW_CHAMPIONS);
    }
}
