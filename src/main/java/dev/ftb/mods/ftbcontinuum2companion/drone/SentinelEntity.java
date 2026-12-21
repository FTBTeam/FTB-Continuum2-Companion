package dev.ftb.mods.ftbcontinuum2companion.drone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.EventHooks;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

public class SentinelEntity extends AbstractDrone {
    public static final TagKey<Block> BREAKABLE =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("continuum2", "sentinel_breakable"));
    public static final TagKey<Block> NATURAL =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("continuum2", "natural"));

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");
    private static final RawAnimation SCAN = RawAnimation.begin().thenLoop("scan");
    private static final RawAnimation HELPER_IDLE = RawAnimation.begin().thenLoop("helper_idle");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");

    private int breakTimer;

    public SentinelEntity(EntityType<? extends SentinelEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide()) {
            applyScaledHealth(DroneConfig.SENTINEL_HEALTH.get());
            getAttribute(Attributes.ARMOR).setBaseValue(DroneConfig.SENTINEL_ARMOR.get());
            getAttribute(Attributes.FLYING_SPEED).setBaseValue(DroneConfig.SENTINEL_SPEED.get());
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(DroneConfig.SENTINEL_DAMAGE.get() * scale());
            getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(DroneConfig.SENTINEL_FOLLOW_RANGE.get());
        }
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new TentacleAttackGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return !(isHacked() && getLastHurtByMob() instanceof Player) && super.canUse();
            }
        });
        targetSelector.addGoal(
                2,
                new NearestAttackableTargetGoal<>(
                        this, Player.class, 10, true, false, p -> p instanceof Player pl && mayTargetPlayer(pl)));
        targetSelector.addGoal(
                3, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false, this::mayTargetMob));
    }

    private boolean mayTargetMob(LivingEntity entity) {
        if (entity instanceof AbstractDrone || entity instanceof Player) {
            return false;
        }
        if (isHacked()) {
            return entity instanceof Enemy
                    && entity.blockPosition().distSqr(home())
                            <= (double) DroneConfig.SENTINEL_GUARD_RADIUS.get()
                                    * DroneConfig.SENTINEL_GUARD_RADIUS.get();
        }
        return (entity instanceof Enemy || entity instanceof Animal)
                && distanceToSqr(entity) <= 16.0 * 16.0
                && !(level() instanceof ServerLevel server && DroneWards.protectedAt(server, entity.blockPosition()));
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (target instanceof Player player && !mayTargetPlayer(player)) {
            target = null;
        }
        super.setTarget(target);
    }

    @Override
    protected ItemStack brokenItem() {
        return new ItemStack(DroneContent.BROKEN_SENTINEL.get());
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive() || isHacked()) {
            return;
        }
        if (++breakTimer >= DroneConfig.SENTINEL_BREAK_INTERVAL.get()) {
            breakTimer = 0;
            breakOne(server);
        }
    }

    private void breakOne(ServerLevel server) {
        if (!server.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) || !EventHooks.canEntityGrief(server, this)) {
            return;
        }
        int reach = DroneConfig.SENTINEL_BREAK_REACH.get();
        BlockPos origin = blockPosition();
        for (int attempt = 0; attempt < 6; attempt++) {
            BlockPos pos = origin.offset(
                    getRandom().nextInt(reach * 2 + 1) - reach,
                    getRandom().nextInt(reach * 2 + 1) - reach,
                    getRandom().nextInt(reach * 2 + 1) - reach);
            if (mayBreak(server, pos)) {
                server.destroyBlock(pos, true, this);
                return;
            }
        }
    }

    private boolean mayBreak(ServerLevel server, BlockPos pos) {
        if (!server.isLoaded(pos)) {
            return false;
        }
        BlockState state = server.getBlockState(pos);
        if (!state.is(BREAKABLE) || state.hasBlockEntity() || DroneWards.protectedAt(server, pos)) {
            return false;
        }
        int r = DroneConfig.SENTINEL_WILDERNESS_RADIUS.get();
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
            if (!server.isLoaded(near)) {
                return false;
            }
            BlockState s = server.getBlockState(near);
            if (s.hasBlockEntity() || !(s.isAir() || s.is(NATURAL))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            triggerAnim("action", "attack");
        }
        return hit;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return DroneContent.sound("sentinel", "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DroneContent.sound("sentinel", "hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DroneContent.sound("sentinel", "death");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(DEATH);
            }
            if (isHacked() && !state.isMoving()) {
                return state.setAndContinue(HELPER_IDLE);
            }
            if (state.isMoving()) {
                return state.setAndContinue(FLY);
            }
            return state.setAndContinue((tickCount / 100) % 3 == 2 ? SCAN : IDLE);
        }));
        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK));
    }

    static final class TentacleAttackGoal extends MeleeAttackGoal {
        TentacleAttackGoal(SentinelEntity sentinel) {
            super(sentinel, 1.3, true);
        }

        @Override
        protected int getAttackInterval() {
            return adjustedTickDelay(DroneConfig.SENTINEL_COOLDOWN.get());
        }
    }
}
