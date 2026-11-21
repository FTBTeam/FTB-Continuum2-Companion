package dev.ftb.mods.ftbcontinuum2companion.compat;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

public final class SmelteryFloorSpawns {
    private static final TagKey<Block> SMELTERY_FLOOR =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "smeltery_floor"));

    private SmelteryFloorSpawns() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(MobSpawnEvent.PositionCheck.class, SmelteryFloorSpawns::onPositionCheck);
    }

    private static void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        MobSpawnType type = event.getSpawnType();
        if (type != MobSpawnType.NATURAL && type != MobSpawnType.CHUNK_GENERATION) {
            return;
        }
        if (event.getLevel()
                .getBlockState(event.getEntity().blockPosition().below())
                .is(SMELTERY_FLOOR)) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }
}
