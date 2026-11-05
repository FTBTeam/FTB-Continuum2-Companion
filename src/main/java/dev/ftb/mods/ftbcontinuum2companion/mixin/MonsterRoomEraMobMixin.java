package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.EraDungeonMobs;
import java.util.Optional;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.MonsterRoomFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MonsterRoomFeature.class)
public abstract class MonsterRoomEraMobMixin {
    @WrapOperation(
            method = "place",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/block/entity/SpawnerBlockEntity;setEntityId(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/util/RandomSource;)V"),
            require = 1)
    private void continuum2$eraMob(
            SpawnerBlockEntity spawner,
            EntityType<?> type,
            RandomSource random,
            Operation<Void> original,
            @Local(argsOnly = true) FeaturePlaceContext<NoneFeatureConfiguration> context) {
        Optional<EntityType<?>> eraMob = EraDungeonMobs.pick(context.level().getLevel(), random);
        if (eraMob.isEmpty()) {
            original.call(spawner, type, random);
            return;
        }
        original.call(spawner, eraMob.get(), random);
        EraDungeonMobs.useDungeonLightRules(spawner);
    }
}
