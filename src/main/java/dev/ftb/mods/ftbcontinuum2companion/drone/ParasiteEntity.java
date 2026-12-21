package dev.ftb.mods.ftbcontinuum2companion.drone;

import dev.ftb.mods.ftbcontinuum2companion.drone.corrupted.CorruptedMobs;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

public class ParasiteEntity extends AbstractDrone {
    public static final TagKey<EntityType<?>> INFECTABLE =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("continuum2", "infectable"));

    private static final RawAnimation HOVER = RawAnimation.begin().thenLoop("hover");
    private static final RawAnimation CLAMP =
            RawAnimation.begin().thenPlay("clamp").thenLoop("infect");
    private static final RawAnimation CLAMPED =
            RawAnimation.begin().thenPlay("clamp").thenLoop("hover");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");

    private int infectTicks;
    private String job = "";
    private int jobTimer;

    public ParasiteEntity(EntityType<? extends ParasiteEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.FLYING_SPEED, 0.55)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide()) {
            applyScaledHealth(DroneConfig.PARASITE_HEALTH.get());
        }
    }

    @Override
    protected ItemStack brokenItem() {
        return new ItemStack(DroneContent.BROKEN_PARASITE.get());
    }

    @Override
    protected void readModule(CompoundTag module) {
        job = module.getString("Effect");
    }

    @Override
    protected CompoundTag writeModule() {
        CompoundTag tag = new CompoundTag();
        if (!job.isEmpty()) {
            tag.putString("Effect", job);
        }
        return tag;
    }

    public int infectProgress() {
        return infectTicks;
    }

    public static boolean isPet(LivingEntity entity) {
        return (entity instanceof TamableAnimal tame && tame.isTame())
                || entity.hasCustomName()
                || (entity instanceof Mob mob && mob.isLeashed())
                || entity.isVehicle();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) {
            return;
        }
        if (isHacked()) {
            tickHelper(server);
        } else {
            tickHostile(server);
        }
    }

    private void tickHostile(ServerLevel server) {
        LivingEntity host = targetEntity();
        if (host != null && (!host.isAlive() || isPet(host) || !CorruptedMobs.canTurn(host))) {
            host = null;
        }
        if (host == null) {
            infectTicks = 0;
            if (droneState() == State.ATTACHED) {
                stopRiding();
            }
            setTargetEntity(null);
            if (tickCount % 20 == 0) {
                host = findHost(server);
                setTargetEntity(host);
                setDroneState(host == null ? State.IDLE : State.SEEK);
            }
            return;
        }
        Vec3 back = host.position().add(0, host.getBbHeight() + 0.05, 0);
        if (droneState() != State.ATTACHED) {
            if (position().distanceToSqr(back) < 1.0) {
                setDroneState(State.ATTACHED);
                playSound(DroneContent.sound("parasite", "attach"), 1.0F, 1.0F);
            } else {
                getNavigation().moveTo(back.x, back.y, back.z, 1.3);
                return;
            }
        }
        setPos(back.x, back.y, back.z);
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
        setYRot(host.getYRot());
        if (++infectTicks >= Math.max(20, (int) (DroneConfig.PARASITE_INFECT_TICKS.get() / scale()))) {
            CorruptedMobs.turn(server, host);
            infectTicks = 0;
            setTargetEntity(null);
            setDroneState(State.IDLE);
        }
    }

    private LivingEntity findHost(ServerLevel server) {
        int range = DroneConfig.PARASITE_SEARCH_RANGE.get();
        List<Mob> mobs = server.getEntitiesOfClass(
                Mob.class,
                getBoundingBox().inflate(range),
                m -> m.isAlive()
                        && m.getType().is(INFECTABLE)
                        && !isPet(m)
                        && CorruptedMobs.canTurn(m)
                        && !beingInfected(server, m)
                        && !DroneWards.protectedAt(server, m.blockPosition()));
        Mob best = null;
        double bestDist = Double.MAX_VALUE;
        for (Mob m : mobs) {
            double d = distanceToSqr(m);
            if (d < bestDist && d <= (double) range * range) {
                best = m;
                bestDist = d;
            }
        }
        return best;
    }

    private boolean beingInfected(ServerLevel server, Mob mob) {
        for (ParasiteEntity other : server.getEntitiesOfClass(
                ParasiteEntity.class, mob.getBoundingBox().inflate(4), p -> p != this && !p.isHacked())) {
            if (other.targetEntityId() == mob.getId()) {
                return true;
            }
        }
        return false;
    }

    private boolean does(String what) {
        return job.isEmpty() || job.equals(what);
    }

    private void tickHelper(ServerLevel server) {
        if (++jobTimer < 40) {
            return;
        }
        jobTimer = 0;
        int r = DroneConfig.PARASITE_WORK_RADIUS.get();
        AABB area = new AABB(home()).inflate(r);
        int step = (tickCount / 40) % 4;
        if (step == 0 && does("breeding")) {
            breed(server, area);
        } else if (step == 1 && does("healing")) {
            heal(server, area);
        } else if (step == 2 && does("replanting")) {
            replant(server, r);
        } else if (step == 3 && does("defense")) {
            defend(server, area);
        }
    }

    private void breed(ServerLevel server, AABB area) {
        List<Animal> animals = server.getEntitiesOfClass(
                Animal.class, area, a -> a.isAlive() && !a.isBaby() && a.canFallInLove() && a.getAge() == 0);
        for (Animal a : animals) {
            for (Animal b : animals) {
                if (a != b && a.getType() == b.getType()) {
                    a.setInLove(null);
                    b.setInLove(null);
                    return;
                }
            }
        }
    }

    private void heal(ServerLevel server, AABB area) {
        for (LivingEntity e : server.getEntitiesOfClass(
                LivingEntity.class,
                area,
                e -> e.isAlive()
                        && e.getHealth() < e.getMaxHealth()
                        && (e instanceof Animal || (e instanceof TamableAnimal t && t.isTame()))
                        && !(e instanceof Enemy))) {
            e.heal((float) (4.0 * scale()));
        }
    }

    private void replant(ServerLevel server, int r) {
        BlockPos home = home();
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-r, -3, -r), home.offset(r, 3, r))) {
            BlockState below = server.getBlockState(pos);
            if (!(below.getBlock() instanceof FarmBlock) || !server.isEmptyBlock(pos.above())) {
                continue;
            }
            Block crop = neighborCrop(server, pos.above());
            if (crop != null) {
                server.setBlockAndUpdate(pos.above(), crop.defaultBlockState());
                return;
            }
        }
    }

    private static Block neighborCrop(ServerLevel server, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            Block b = server.getBlockState(near).getBlock();
            if (b instanceof CropBlock) {
                return b;
            }
        }
        return Blocks.WHEAT;
    }

    private void defend(ServerLevel server, AABB area) {
        for (Mob m : server.getEntitiesOfClass(Mob.class, area, m -> m instanceof Enemy && m.isAlive())) {
            if (distanceToSqr(m) < 36) {
                m.hurt(damageSources().mobAttack(this), 4.0F);
            } else {
                getNavigation().moveTo(m, 1.3);
            }
            return;
        }
    }

    @Override
    protected void onHacked(Player by) {
        infectTicks = 0;
        setTargetEntity(null);
        setDroneState(State.IDLE);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("InfectTicks", infectTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        infectTicks = tag.getInt("InfectTicks");
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return DroneContent.sound("parasite", "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DroneContent.sound("parasite", "hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DroneContent.sound("parasite", "death");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(DEATH);
            }
            if (droneState() == State.ATTACHED) {
                return state.setAndContinue(isHacked() ? CLAMPED : CLAMP);
            }
            return state.setAndContinue(HOVER);
        }));
    }
}
