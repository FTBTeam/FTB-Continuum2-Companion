package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;

public final class EraDungeonMobs {
    private static final String TAG_PREFIX = "dungeon_mobs/";
    private static final int MAX_BLOCK_LIGHT = 0;
    private static final int MAX_SKY_LIGHT = 15;

    private EraDungeonMobs() {}

    public static Optional<EntityType<?>> pick(ServerLevel level, RandomSource random) {
        return TimeVaultEras.eraFor(level).flatMap(era -> {
            TagKey<EntityType<?>> tag = TagKey.create(
                    Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("continuum2", TAG_PREFIX + era.id()));
            return BuiltInRegistries.ENTITY_TYPE
                    .getTag(tag)
                    .flatMap(set -> set.getRandomElement(random))
                    .map(Holder::value);
        });
    }

    public static void useDungeonLightRules(SpawnerBlockEntity spawner) {
        BaseSpawner base = spawner.getSpawner();
        CompoundTag tag = base.save(new CompoundTag());
        CompoundTag data = tag.getCompound("SpawnData");
        CompoundTag rules = new CompoundTag();
        rules.put("block_light_limit", range(0, MAX_BLOCK_LIGHT));
        rules.put("sky_light_limit", range(0, MAX_SKY_LIGHT));
        data.put("custom_spawn_rules", rules);
        tag.put("SpawnData", data);
        tag.remove("SpawnPotentials");
        base.load(null, spawner.getBlockPos(), tag);
    }

    private static CompoundTag range(int min, int max) {
        CompoundTag range = new CompoundTag();
        range.putInt("min_inclusive", min);
        range.putInt("max_inclusive", max);
        return range;
    }
}
