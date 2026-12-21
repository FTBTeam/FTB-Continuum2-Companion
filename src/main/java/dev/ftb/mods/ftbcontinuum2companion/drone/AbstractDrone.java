package dev.ftb.mods.ftbcontinuum2companion.drone;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class AbstractDrone extends PathfinderMob implements GeoEntity {
    public enum State {
        IDLE,
        SEEK,
        ATTACHED,
        DEAD
    }

    private static final EntityDataAccessor<Byte> STATE =
            SynchedEntityData.defineId(AbstractDrone.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> HACKED =
            SynchedEntityData.defineId(AbstractDrone.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<BlockPos>> TARGET_POS =
            SynchedEntityData.defineId(AbstractDrone.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Integer> TARGET_ENTITY =
            SynchedEntityData.defineId(AbstractDrone.class, EntityDataSerializers.INT);

    public static final int WANDER_RADIUS = 16;
    private static final int PLAYER_NEAR = 128;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID owner;
    private UUID targetEntityUuid;
    private BlockPos home;
    private int workTicks;
    private int idleTicks;
    private boolean crafted;
    private int progression;

    protected AbstractDrone(EntityType<? extends AbstractDrone> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
        setPersistenceRequired();
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, (byte) State.IDLE.ordinal());
        builder.define(HACKED, false);
        builder.define(TARGET_POS, Optional.empty());
        builder.define(TARGET_ENTITY, -1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(8, new HomeStrollGoal(this));
    }

    public State droneState() {
        return State.values()[entityData.get(STATE)];
    }

    public void setDroneState(State state) {
        entityData.set(STATE, (byte) state.ordinal());
    }

    public boolean isHacked() {
        return entityData.get(HACKED);
    }

    public boolean isCrafted() {
        return crafted;
    }

    public UUID owner() {
        return owner;
    }

    public Optional<BlockPos> targetPos() {
        return entityData.get(TARGET_POS);
    }

    public void setTargetPos(BlockPos pos) {
        entityData.set(TARGET_POS, Optional.ofNullable(pos));
    }

    public int targetEntityId() {
        return entityData.get(TARGET_ENTITY);
    }

    public void setTargetEntity(LivingEntity entity) {
        entityData.set(TARGET_ENTITY, entity == null ? -1 : entity.getId());
        targetEntityUuid = entity == null ? null : entity.getUUID();
    }

    public LivingEntity targetEntity() {
        if (!(level() instanceof ServerLevel server) || targetEntityUuid == null) {
            return null;
        }
        return server.getEntity(targetEntityUuid) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    public BlockPos home() {
        if (home == null) {
            home = blockPosition();
        }
        return home;
    }

    public void setHome(BlockPos pos) {
        home = pos;
    }

    public int progression() {
        return progression;
    }

    public double scale() {
        return 1.0 + DroneConfig.PROGRESSION_STEP.get() * progression;
    }

    protected void applyScaledHealth(double base) {
        net.minecraft.world.entity.ai.attributes.AttributeInstance max =
                getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        double value = base * scale();
        if (max != null && max.getBaseValue() != value) {
            float fraction = getHealth() / getMaxHealth();
            max.setBaseValue(value);
            setHealth(Math.max(1.0F, fraction * getMaxHealth()));
        }
    }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(
            net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty,
            net.minecraft.world.entity.MobSpawnType spawnType,
            net.minecraft.world.entity.SpawnGroupData data) {
        if (level().getNearestPlayer(this, 64) instanceof net.minecraft.server.level.ServerPlayer player) {
            progression = dev.ftb.mods.ftbcontinuum2companion.incursion.IncursionProgress.readingsBeyondFirst(player);
        }
        return super.finalizeSpawn(level, difficulty, spawnType, data);
    }

    public void hack(Player by) {
        if (by instanceof net.minecraft.server.level.ServerPlayer player) {
            progression = dev.ftb.mods.ftbcontinuum2companion.incursion.IncursionProgress.readingsBeyondFirst(player);
        }
        onHacked(by);
        entityData.set(HACKED, true);
        owner = by == null ? null : by.getUUID();
        home = blockPosition();
        setHealth(getMaxHealth());
        setTarget(null);
        setLastHurtByMob(null);
        workTicks = 0;
    }

    public void placeCrafted(Player by, CompoundTag moduleData) {
        crafted = true;
        readModule(moduleData);
        hack(by);
    }

    protected void onHacked(Player by) {}

    protected void readModule(CompoundTag moduleData) {}

    protected CompoundTag writeModule() {
        return new CompoundTag();
    }

    protected abstract ItemStack brokenItem();

    public boolean mayTargetPlayer(Player player) {
        if (isHacked() || player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (level().getDifficulty() == Difficulty.PEACEFUL) {
            return player == getLastHurtByMob();
        }
        if (level() instanceof ServerLevel server && DroneWards.protectedAt(server, player.blockPosition())) {
            return player == getLastHurtByMob();
        }
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        if (isHacked() && ++workTicks >= DroneConfig.WORK_TICKS.get()) {
            ItemStack broken = brokenItem();
            if (!broken.isEmpty()) {
                DroneModules.write(broken, writeModule());
                spawnAtLocation(broken);
            }
            onBreak();
            discard();
        }
    }

    protected void onBreak() {}

    @Override
    public void checkDespawn() {
        if (isHacked() || droneState() == State.ATTACHED) {
            idleTicks = 0;
            return;
        }
        if (level().getNearestPlayer(this, PLAYER_NEAR) != null) {
            idleTicks = 0;
            return;
        }
        if (++idleTicks >= DroneConfig.IDLE_DESPAWN_TICKS.get()) {
            discard();
        }
    }

    @Override
    public boolean shouldDespawnInPeaceful() {
        return !isHacked();
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(
            double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {}

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(DroneContent.HACKING_MODULE.get())) {
            if (!level().isClientSide()) {
                if (isHacked()) {
                    player.displayClientMessage(Component.translatable("message.continuum2.hack_refused"), true);
                } else {
                    hack(player);
                    held.consume(1, player);
                    player.displayClientMessage(Component.translatable("message.continuum2.hack_success"), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable>
            getDefaultLootTable() {
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> base =
                super.getDefaultLootTable();
        if (!isHacked()) {
            return base;
        }
        return net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.LOOT_TABLE,
                base.location().withSuffix("_helper"));
    }

    @Override
    public void die(DamageSource source) {
        if (!isHacked()
                && source.getEntity() instanceof net.minecraft.server.level.ServerPlayer player
                && player.getServer() != null) {
            net.minecraft.advancements.AdvancementHolder first = player.getServer()
                    .getAdvancements()
                    .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ftb", "lore/first_incursion"));
            if (first != null) {
                for (String criterion : first.value().criteria().keySet()) {
                    player.getAdvancements().award(first, criterion);
                }
            }
        }
        setDroneState(State.DEAD);
        super.die(source);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("DroneState", entityData.get(STATE));
        tag.putBoolean("Hacked", isHacked());
        tag.putBoolean("Crafted", crafted);
        tag.putInt("WorkTicks", workTicks);
        tag.putInt("Progression", progression);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        if (targetEntityUuid != null) {
            tag.putUUID("TargetEntity", targetEntityUuid);
        }
        targetPos().ifPresent(pos -> tag.put("TargetPos", NbtUtils.writeBlockPos(pos)));
        tag.put("Home", NbtUtils.writeBlockPos(home()));
        tag.put("Module", writeModule());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int state = tag.getByte("DroneState");
        entityData.set(STATE, (byte) Math.max(0, Math.min(State.values().length - 1, state)));
        entityData.set(HACKED, tag.getBoolean("Hacked"));
        crafted = tag.getBoolean("Crafted");
        workTicks = tag.getInt("WorkTicks");
        progression = tag.getInt("Progression");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        targetEntityUuid = tag.hasUUID("TargetEntity") ? tag.getUUID("TargetEntity") : null;
        setTargetPos(NbtUtils.readBlockPos(tag, "TargetPos").orElse(null));
        home = NbtUtils.readBlockPos(tag, "Home").orElse(null);
        readModule(tag.getCompound("Module"));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    protected boolean nearHome(Vec3 pos, double radius) {
        return home().getCenter().distanceToSqr(pos) <= radius * radius;
    }

    static final class HomeStrollGoal extends RandomStrollGoal {
        private final AbstractDrone drone;

        HomeStrollGoal(AbstractDrone drone) {
            super(drone, 1.0, 60);
            this.drone = drone;
        }

        @Override
        public boolean canUse() {
            return drone.droneState() != State.ATTACHED && drone.getTarget() == null && super.canUse();
        }

        @Override
        protected Vec3 getPosition() {
            BlockPos home = drone.home();
            for (int i = 0; i < 10; i++) {
                int dx = drone.getRandom().nextInt(WANDER_RADIUS * 2 + 1) - WANDER_RADIUS;
                int dz = drone.getRandom().nextInt(WANDER_RADIUS * 2 + 1) - WANDER_RADIUS;
                int dy = drone.getRandom().nextInt(7) - 2;
                BlockPos pos = home.offset(dx, dy, dz);
                if (drone.level().isEmptyBlock(pos) && pos.distSqr(home) <= WANDER_RADIUS * WANDER_RADIUS) {
                    return Vec3.atCenterOf(pos);
                }
            }
            return null;
        }
    }
}
