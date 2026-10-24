package dev.ftb.mods.ftbcontinuum2companion.compat;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

public final class WildHostility {
    private static final TagKey<EntityType<?>> HOSTILE_WHEN_WILD = TagKey.create(
            Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("continuum2", "hostile_when_wild"));

    private WildHostility() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, WildHostility::onJoin);
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()
                || !(event.getEntity() instanceof PathfinderMob mob)
                || !mob.getType().is(HOSTILE_WHEN_WILD)) {
            return;
        }
        mob.targetSelector.addGoal(
                3, new NearestAttackableTargetGoal<>(mob, Player.class, 10, true, false, target -> isWild(mob)));
    }

    private static boolean isWild(Mob mob) {
        return !(mob instanceof TamableAnimal tamable) || !tamable.isTame();
    }
}
