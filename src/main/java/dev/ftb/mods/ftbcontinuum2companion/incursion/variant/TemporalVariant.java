package dev.ftb.mods.ftbcontinuum2companion.incursion.variant;

import com.mojang.authlib.properties.Property;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.joml.Vector3f;

public class TemporalVariant extends Monster {
    private static final EntityDataAccessor<Optional<UUID>> SOURCE =
            SynchedEntityData.defineId(TemporalVariant.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> SOURCE_NAME =
            SynchedEntityData.defineId(TemporalVariant.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> SKIN_VALUE =
            SynchedEntityData.defineId(TemporalVariant.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> SKIN_SIGNATURE =
            SynchedEntityData.defineId(TemporalVariant.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> AIMING =
            SynchedEntityData.defineId(TemporalVariant.class, EntityDataSerializers.BOOLEAN);

    static final ResourceLocation RIFLE = ResourceLocation.fromNamespaceAndPath("nautec", "atlantean_rifle");
    static final ResourceLocation JACKHAMMER = ResourceLocation.fromNamespaceAndPath("adv_rocketry", "jackhammer");
    private static final DustParticleOptions BEAM = new DustParticleOptions(new Vector3f(0.25F, 0.85F, 1.0F), 0.7F);

    private int provokedTicks;

    public TemporalVariant(EntityType<? extends TemporalVariant> type, Level level) {
        super(type, level);
        xpReward = 2;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setDropChance(slot, 0.0F);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.ATTACK_DAMAGE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SOURCE, Optional.empty());
        builder.define(SOURCE_NAME, "");
        builder.define(SKIN_VALUE, "");
        builder.define(SKIN_SIGNATURE, "");
        builder.define(AIMING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new RifleGoal(this));
        goalSelector.addGoal(3, new OreMiningGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(TemporalVariant.class));
        targetSelector.addGoal(
                2,
                new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> !OreMiningGoal.busy(this)));
    }

    public static Item rifle() {
        return BuiltInRegistries.ITEM.get(RIFLE);
    }

    public static Item jackhammer() {
        return BuiltInRegistries.ITEM.get(JACKHAMMER);
    }

    public void hold(Item item) {
        if (item != Items.AIR && !getMainHandItem().is(item)) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item));
            setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
    }

    public void copyFrom(UUID id, String name, Property textures) {
        entityData.set(SOURCE, Optional.of(id));
        entityData.set(SOURCE_NAME, name);
        if (textures != null) {
            entityData.set(SKIN_VALUE, textures.value());
            entityData.set(SKIN_SIGNATURE, textures.signature() == null ? "" : textures.signature());
        }
        setCustomName(Component.translatable("entity.continuum2.temporal_variant.named", name));
    }

    public Optional<UUID> sourceId() {
        return entityData.get(SOURCE);
    }

    public String sourceName() {
        return entityData.get(SOURCE_NAME);
    }

    public String skinValue() {
        return entityData.get(SKIN_VALUE);
    }

    public String skinSignature() {
        return entityData.get(SKIN_SIGNATURE);
    }

    public boolean isAiming() {
        return entityData.get(AIMING);
    }

    void setAiming(boolean aiming) {
        entityData.set(AIMING, aiming);
    }

    public boolean provoked() {
        return provokedTicks > 0 || getTarget() != null;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof LivingEntity) {
            provokedTicks = 400;
        }
        return hurt;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (provokedTicks > 0) {
            provokedTicks--;
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(
            ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type, SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, type, data);
        VariantConfig.applyHealth(this);
        hold(rifle());
        return out;
    }

    @Override
    protected void populateDefaultEquipmentSlots(
            net.minecraft.util.RandomSource random, DifficultyInstance difficulty) {}

    void fireAt(ServerLevel level, LivingEntity target) {
        Vec3 eye = getEyePosition();
        Vec3 aim = target.getBoundingBox().getCenter();
        double dx = aim.x - eye.x;
        double dy = aim.y - eye.y;
        double dz = aim.z - eye.z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(dy, flat) * Mth.RAD_TO_DEG);
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        setXRot(pitch);
        yRotO = yaw;
        xRotO = pitch;
        float damage = VariantConfig.DAMAGE.get().floatValue();
        if (ModList.get().isLoaded("nautec")) {
            RifleBridge.fire(level, this, damage);
        } else {
            target.hurt(damageSources().mobAttack(this), damage);
        }
        double dist = eye.distanceTo(aim);
        Vec3 step = aim.subtract(eye).normalize().scale(0.5);
        Vec3 p = eye.add(step);
        for (double d = 0.5; d < dist; d += 0.5) {
            level.sendParticles(BEAM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            p = p.add(step);
        }
        level.playSound(
                null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.35F, 1.9F);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel
                && source.getEntity() instanceof ServerPlayer player
                && player.getRandom().nextDouble() < VariantConfig.REWARD_CHANCE.get()
                && ModList.get().isLoaded("ftbeconomy")) {
            long amount =
                    Mth.nextInt(player.getRandom(), VariantConfig.REWARD_MIN.get(), VariantConfig.REWARD_MAX.get());
            if (amount > 0) {
                dev.ftb.mods.ftbcontinuum2companion.compat.ftbeconomy.ExoticMatterCurrency.give(player, amount);
                player.sendSystemMessage(Component.translatable("message.continuum2.temporal_variant.reward", amount)
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) {
            OreMiningGoal.forget(this);
        }
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        sourceId().ifPresent(id -> tag.putUUID("Source", id));
        tag.putString("SourceName", sourceName());
        tag.putString("SkinValue", skinValue());
        tag.putString("SkinSignature", skinSignature());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Source")) {
            entityData.set(SOURCE, Optional.of(tag.getUUID("Source")));
        }
        entityData.set(SOURCE_NAME, tag.getString("SourceName"));
        entityData.set(SKIN_VALUE, tag.getString("SkinValue"));
        entityData.set(SKIN_SIGNATURE, tag.getString("SkinSignature"));
    }

    static boolean canMine(Mob mob) {
        return mob.level() instanceof ServerLevel level
                && net.neoforged.neoforge.event.EventHooks.canEntityGrief(level, mob);
    }

    static boolean breakable(ServerLevel level, BlockPos pos) {
        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
        return !state.isAir()
                && !state.hasBlockEntity()
                && state.getDestroySpeed(level, pos) >= 0
                && state.getFluidState().isEmpty()
                && !dev.ftb.mods.ftbcontinuum2companion.drone.DroneClaims.claimed(level, pos);
    }
}
