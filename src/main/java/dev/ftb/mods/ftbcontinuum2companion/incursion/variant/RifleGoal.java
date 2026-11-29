package dev.ftb.mods.ftbcontinuum2companion.incursion.variant;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

final class RifleGoal extends Goal {
    private final TemporalVariant variant;
    private int cooldown;
    private int repath;

    RifleGoal(TemporalVariant variant) {
        this.variant = variant;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = variant.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public void start() {
        variant.hold(TemporalVariant.rifle());
        cooldown = 10 + variant.getRandom().nextInt(20);
    }

    @Override
    public void stop() {
        variant.setAiming(false);
        variant.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = variant.getTarget();
        if (target == null || !(variant.level() instanceof ServerLevel level)) {
            return;
        }
        variant.hold(TemporalVariant.rifle());
        int range = VariantConfig.RIFLE_RANGE.get();
        boolean inRange = variant.distanceToSqr(target) <= (double) range * range;
        boolean sees = variant.getSensing().hasLineOfSight(target);
        variant.getLookControl().setLookAt(target, 60.0F, 60.0F);
        if (!inRange || !sees) {
            variant.setAiming(false);
            if (--repath <= 0) {
                repath = 10;
                variant.getNavigation().moveTo(target, 1.0);
            }
            return;
        }
        if (variant.distanceToSqr(target) < 36.0) {
            variant.getNavigation().stop();
        } else if (--repath <= 0) {
            repath = 20;
            variant.getNavigation().moveTo(target, 0.6);
        }
        variant.setAiming(true);
        if (--cooldown <= 0) {
            variant.fireAt(level, target);
            cooldown = VariantConfig.FIRE_INTERVAL.get() + variant.getRandom().nextInt(10);
        }
    }
}
