package dev.ftb.mods.ftbcontinuum2companion.dino;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.crafting.CompoundIngredient;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class GallimimusEntity extends TamableAnimal
        implements Saddleable, PlayerRideableJumping, SaddledDino, GeoEntity {
    private static final EntityDataAccessor<Boolean> DATA_SADDLED =
            SynchedEntityData.defineId(GallimimusEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_EMERGING =
            SynchedEntityData.defineId(GallimimusEntity.class, EntityDataSerializers.BOOLEAN);
    private static final TagKey<Item> RAW_BEEF =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "foods/raw_beef"));
    private static final TagKey<Item> COOKED_BEEF =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "foods/cooked_beef"));
    private static final Ingredient TAMING_FOOD = Ingredient.of(RAW_BEEF);
    private static final Ingredient HEALING_FOOD =
            CompoundIngredient.of(Ingredient.of(RAW_BEEF), Ingredient.of(COOKED_BEEF));
    private static final double RUN_SPEED_SQR = 0.08;
    private static final float WALK_THRESHOLD = 0.02F;
    private static final float GALLOP_THRESHOLD = 0.9F;
    private static final double RENDER_REACH = 2.25;
    private static final int SPAWN_TICKS = 35;
    private static final int JUMP_SLOW_FALL_TICKS = 40;
    private static final int AMBIENT_SOUND_INTERVAL = 400;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.gallimimus.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.gallimimus.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.gallimimus.run");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("animation.gallimimus.sit");
    private static final RawAnimation JUMP = RawAnimation.begin().thenPlayAndHold("animation.gallimimus.jump");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("animation.gallimimus.death");
    private static final RawAnimation SPAWN = RawAnimation.begin().thenPlay("animation.gallimimus.spawn");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.gallimimus.hurt");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.gallimimus.attack");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private float playerJumpPendingScale;
    private boolean riderJumping;
    private boolean jumpSlowFall;
    private boolean jumpLeftGround;

    @Nullable
    private Seat seat;

    public GallimimusEntity(EntityType<? extends GallimimusEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.JUMP_STRENGTH, 1.3);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6) {
            @Override
            protected boolean shouldPanic() {
                return !isTame() && super.shouldPanic();
            }
        });
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.4, true));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(
                5,
                new TemptGoal(
                        this,
                        1.2,
                        CompoundIngredient.of(HEALING_FOOD, Ingredient.of(Dinosaurs.GOLDEN_STEAK.get())),
                        false));
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return isTame() && super.canUse();
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SADDLED, false);
        builder.define(DATA_EMERGING, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Saddled", isSaddled());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_SADDLED, tag.getBoolean("Saddled"));
    }

    @Override
    public SpawnGroupData finalizeSpawn(
            ServerLevelAccessor level,
            DifficultyInstance difficulty,
            MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        entityData.set(DATA_EMERGING, true);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isEmerging()) {
            if (tickCount == 1) {
                playSound(DinoSounds.GALLIMIMUS_SPAWN.get(), getSoundVolume(), getVoicePitch());
            } else if (tickCount >= SPAWN_TICKS) {
                entityData.set(DATA_EMERGING, false);
            }
        }
        if (!level().isClientSide && jumpSlowFall) {
            tickJumpSlowFall();
        }
    }

    private void tickJumpSlowFall() {
        if (!hasEffect(MobEffects.SLOW_FALLING)) {
            jumpSlowFall = false;
            return;
        }
        resetFallDistance();
        if (!onGround()) {
            jumpLeftGround = true;
        } else if (jumpLeftGround) {
            removeEffect(MobEffects.SLOW_FALLING);
            jumpSlowFall = false;
        }
    }

    public boolean isEmerging() {
        return entityData.get(DATA_EMERGING);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isEmerging();
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Dinosaurs.GOLDEN_STEAK);
    }

    @Override
    public boolean canFallInLove() {
        return isTame() && super.canFallInLove();
    }

    @Override
    @Nullable
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        GallimimusEntity child = Dinosaurs.GALLIMIMUS.get().create(level);
        if (child != null) {
            child.entityData.set(DATA_EMERGING, true);
            if (isTame()) {
                child.setOwnerUUID(getOwnerUUID());
                child.setTame(true, true);
            }
        }
        return child;
    }

    @Override
    protected void usePlayerItem(Player player, InteractionHand hand, ItemStack stack) {
        super.usePlayerItem(player, hand, stack);
        playSound(DinoSounds.GALLIMIMUS_EAT.get(), 1.0F, getVoicePitch());
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide;

        if (!isTame()) {
            if (TAMING_FOOD.test(stack)) {
                if (!client) {
                    usePlayerItem(player, hand, stack);
                    if (random.nextInt(3) == 0 && !EventHooks.onAnimalTame(this, player)) {
                        tame(player);
                        setOrderedToSit(false);
                        level().broadcastEntityEvent(this, (byte) 7);
                    } else {
                        level().broadcastEntityEvent(this, (byte) 6);
                    }
                }
                return InteractionResult.sidedSuccess(client);
            }
            return super.mobInteract(player, hand);
        }

        if (HEALING_FOOD.test(stack) && getHealth() < getMaxHealth()) {
            if (!client) {
                usePlayerItem(player, hand, stack);
                heal(4.0F);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (stack.is(Items.SADDLE) && isSaddleable() && !isSaddled()) {
            if (!client) {
                equipSaddle(stack, SoundSource.NEUTRAL);
                stack.consume(1, player);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (stack.is(Items.SHEARS) && isSaddled() && !isVehicle() && isOwnedBy(player)) {
            if (!client) {
                removeSaddle();
                stack.hurtAndBreak(1, player, getSlotForHand(hand));
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (player.isSecondaryUseActive() && isOwnedBy(player)) {
            if (!client) {
                setOrderedToSit(!isOrderedToSit());
                navigation.stop();
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (isSaddled() && !isVehicle() && !isBaby() && !isFood(stack)) {
            if (!client) {
                setOrderedToSit(false);
                setTarget(null);
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(client);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void tame(Player player) {
        super.tame(player);
        BoneWhistleCalls.record(this);
    }

    @Override
    public boolean isSaddleable() {
        return isAlive() && isTame() && !isBaby();
    }

    @Override
    public void equipSaddle(ItemStack stack, @Nullable SoundSource source) {
        entityData.set(DATA_SADDLED, true);
        if (source != null) {
            level().playSound(null, this, SoundEvents.HORSE_SADDLE, source, 0.5F, 1.0F);
        }
    }

    private void removeSaddle() {
        entityData.set(DATA_SADDLED, false);
        spawnAtLocation(Items.SADDLE, 1);
        playSound(SoundEvents.SHEEP_SHEAR, 1.0F, 1.0F);
    }

    @Override
    public boolean isSaddled() {
        return entityData.get(DATA_SADDLED);
    }

    @Override
    public void setSeat(@Nullable Seat seat) {
        this.seat = seat;
    }

    @Override
    @Nullable
    public Seat getSeat() {
        return seat;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        return seat != null
                ? seat.offset().yRot(-yBodyRot * Mth.DEG_TO_RAD)
                : super.getPassengerAttachmentPoint(entity, dimensions, partialTick);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(RENDER_REACH, 0.0, RENDER_REACH);
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (isSaddled()) {
            spawnAtLocation(Items.SADDLE);
        }
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(isVehicle() ? null : target);
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        if (target instanceof Creeper || target instanceof Ghast || target instanceof ArmorStand) {
            return false;
        }
        if (target instanceof TamableAnimal pet && pet.isTame()) {
            return pet.getOwner() != owner;
        }
        if (target instanceof AbstractHorse horse && horse.isTamed()) {
            return false;
        }
        return !(target instanceof Player player
                && owner instanceof Player ownerPlayer
                && !ownerPlayer.canHarmPlayer(player));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        triggerAnim("action", "attack");
        playSound(DinoSounds.GALLIMIMUS_ATTACK.get(), getSoundVolume(), getVoicePitch());
        return super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive()) {
            triggerAnim("action", "hurt");
        }
        return hurt;
    }

    @Override
    public int getAmbientSoundInterval() {
        return AMBIENT_SOUND_INTERVAL;
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return DinoSounds.GALLIMIMUS_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DinoSounds.GALLIMIMUS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DinoSounds.GALLIMIMUS_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (state.liquid()) {
            return;
        }
        if (walkAnimation.speed() > GALLOP_THRESHOLD) {
            playSound(DinoSounds.GALLIMIMUS_GALLOP.get(), 0.3F, 1.0F);
        } else {
            playSound(DinoSounds.GALLIMIMUS_STEP.get(), 0.15F, 1.0F);
        }
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        return isSaddled() && getFirstPassenger() instanceof Player player ? player : super.getControllingPassenger();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        float strafe = player.xxa * 0.5F;
        float forward = player.zza;
        if (forward <= 0.0F) {
            forward *= 0.25F;
        }
        return new Vec3(strafe, 0.0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        setRot(player.getYRot(), player.getXRot() * 0.5F);
        yRotO = yBodyRot = yHeadRot = getYRot();
        setSprinting(player.isSprinting() && player.zza > 0.0F);
        if (isInWater() && getFluidHeight(FluidTags.WATER) > getFluidJumpThreshold()) {
            jumpInLiquid(FluidTags.WATER);
        }

        if (onGround() && playerJumpPendingScale == 0.0F) {
            riderJumping = false;
        }
        if (playerJumpPendingScale > 0.0F && !riderJumping && onGround()) {
            executeRidersJump(playerJumpPendingScale, travelVector);
        }
        playerJumpPendingScale = 0.0F;
    }

    private void executeRidersJump(float scale, Vec3 travelVector) {
        Vec3 motion = getDeltaMovement();
        setDeltaMovement(motion.x, getJumpPower(scale), motion.z);
        riderJumping = true;
        hasImpulse = true;
        CommonHooks.onLivingJump(this);
        playSound(DinoSounds.GALLIMIMUS_JUMP.get(), 0.4F, 1.0F);
        if (travelVector.z > 0.0) {
            float sin = Mth.sin(getYRot() * Mth.DEG_TO_RAD);
            float cos = Mth.cos(getYRot() * Mth.DEG_TO_RAD);
            setDeltaMovement(getDeltaMovement().add(-0.4F * sin * scale, 0.0, 0.4F * cos * scale));
        }
    }

    @Override
    public boolean canJump() {
        return isSaddled();
    }

    @Override
    public void onPlayerJump(int jumpPower) {
        if (isSaddled()) {
            playerJumpPendingScale = jumpPower >= 90 ? 1.0F : 0.4F + 0.4F * Math.max(jumpPower, 0) / 90.0F;
        }
    }

    @Override
    public void handleStartJump(int jumpPower) {
        if (!level().isClientSide && onGround()) {
            addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, JUMP_SLOW_FALL_TICKS, 0, false, false, false));
            jumpSlowFall = true;
            jumpLeftGround = false;
        }
    }

    @Override
    public void handleStopJump() {}

    private boolean isAirborne() {
        return !onGround() && !isInWater() && !isPassenger();
    }

    private boolean isRunning() {
        return isSprinting() || getDeltaMovement().horizontalDistanceSqr() > RUN_SPEED_SQR;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(DEATH);
            }
            if (isEmerging()) {
                return state.setAndContinue(SPAWN);
            }
            if (isInSittingPose()) {
                return state.setAndContinue(SIT);
            }
            if (isAirborne()) {
                return state.setAndContinue(JUMP);
            }
            if (state.getLimbSwingAmount() > WALK_THRESHOLD) {
                return state.setAndContinue(isRunning() ? RUN : WALK);
            }
            return state.setAndContinue(IDLE);
        }));
        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP)
                .triggerableAnim("hurt", HURT)
                .triggerableAnim("attack", ATTACK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
