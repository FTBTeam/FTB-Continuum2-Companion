package dev.ftb.mods.ftbcontinuum2companion.drone.corrupted;

import dev.ftb.mods.ftbcontinuum2companion.drone.AbstractDrone;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;

public final class CorruptedAi {
    private CorruptedAi() {}

    public static void goals(PathfinderMob mob) {
        mob.goalSelector.addGoal(0, new FloatGoal(mob));
        mob.goalSelector.addGoal(2, new MeleeAttackGoal(mob, 1.25, true));
        mob.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(mob, 1.0));
        mob.goalSelector.addGoal(7, new LookAtPlayerGoal(mob, Player.class, 6.0F));
        mob.goalSelector.addGoal(8, new RandomLookAroundGoal(mob));
        mob.targetSelector.addGoal(1, new HurtByTargetGoal(mob));
        mob.targetSelector.addGoal(
                2,
                new NearestAttackableTargetGoal<>(
                        mob, Player.class, 10, true, false, p -> p instanceof Player pl && mayTarget(mob, pl)));
        mob.targetSelector.addGoal(
                3,
                new NearestAttackableTargetGoal<>(
                        mob,
                        Animal.class,
                        10,
                        true,
                        false,
                        e -> !(e instanceof Corrupted) && !(e instanceof AbstractDrone)));
    }

    public static boolean mayTarget(LivingEntity mob, Player player) {
        if (player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (mob.level().getDifficulty() == Difficulty.PEACEFUL) {
            return player == mob.getLastHurtByMob();
        }
        return true;
    }
}
