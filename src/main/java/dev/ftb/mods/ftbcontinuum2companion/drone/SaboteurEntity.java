package dev.ftb.mods.ftbcontinuum2companion.drone;

import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import dev.ftb.mods.ftbcontinuum2companion.drone.machine.DroneMachines;
import dev.ftb.mods.ftbcontinuum2companion.drone.machine.MachineLeases;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

public class SaboteurEntity extends AbstractDrone {
    public enum Effect {
        ENERGY,
        SPEED,
        OUTPUT,
        VOLTAGE;

        public String key() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        static Effect byName(String name) {
            for (Effect e : values()) {
                if (e.key().equals(name)) {
                    return e;
                }
            }
            return null;
        }
    }

    private static final EntityDataAccessor<Byte> EFFECT =
            SynchedEntityData.defineId(SaboteurEntity.class, EntityDataSerializers.BYTE);
    private static final Map<GlobalPos, UUID> CLAIMS = new HashMap<>();
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");
    private static final RawAnimation ATTACH =
            RawAnimation.begin().thenPlay("attach").thenLoop("drain");
    private static final RawAnimation DRAIN = RawAnimation.begin().thenLoop("drain");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");

    private final List<ItemStack> stolen = new ArrayList<>();
    private long buffer = -1;
    private int pausedCheck;
    private boolean paused;
    private Direction face;

    public SaboteurEntity(EntityType<? extends SaboteurEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.FLYING_SPEED, 0.5)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(EFFECT, (byte) 0);
    }

    public Effect effect() {
        return Effect.values()[Math.max(0, Math.min(Effect.values().length - 1, entityData.get(EFFECT)))];
    }

    public void setEffect(Effect effect) {
        entityData.set(EFFECT, (byte) effect.ordinal());
    }

    public void rollEffect() {
        setEffect(Effect.values()[getRandom().nextInt(3)]);
    }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(
            net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty,
            net.minecraft.world.entity.MobSpawnType spawnType,
            net.minecraft.world.entity.SpawnGroupData data) {
        rollEffect();
        return super.finalizeSpawn(level, difficulty, spawnType, data);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide()) {
            applyScaledHealth(DroneConfig.SABOTEUR_HEALTH.get());
        }
    }

    @Override
    protected ItemStack brokenItem() {
        return new ItemStack(DroneContent.BROKEN_SABOTEUR.get());
    }

    @Override
    protected void readModule(CompoundTag module) {
        Effect effect = Effect.byName(module.getString("Effect"));
        if (effect != null) {
            setEffect(effect);
        }
        if (module.contains("Buffer")) {
            buffer = module.getLong("Buffer");
        }
    }

    @Override
    protected CompoundTag writeModule() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Effect", effect().key());
        return tag;
    }

    @Override
    protected void onHacked(Player by) {
        dropStolen();
        buffer = (long) (DroneConfig.SABOTEUR_ENERGY_BUFFER.get() * scale());
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) {
            return;
        }
        if (droneState() == State.ATTACHED) {
            tickAttached(server);
        } else if (tickCount % 20 == 0) {
            seek(server);
        } else if (droneState() == State.SEEK) {
            targetPos().ifPresent(pos -> approach(server, pos));
        }
    }

    private void seek(ServerLevel server) {
        BlockEntity machine = targetPos().map(server::getBlockEntity).orElse(null);
        if (machine == null
                || !DroneMachines.isMachine(machine)
                || !claimFree(server, machine.getBlockPos())
                || !mayReach(server, machine.getBlockPos())) {
            release(server);
            machine = DroneMachines.loudest(
                    server,
                    blockPosition(),
                    DroneConfig.SABOTEUR_SEARCH_RANGE.get(),
                    be -> claimFree(server, be.getBlockPos()) && mayReach(server, be.getBlockPos()));
            if (machine == null) {
                setDroneState(State.IDLE);
                setTargetPos(null);
                return;
            }
            setTargetPos(machine.getBlockPos());
            CLAIMS.put(GlobalPos.of(server.dimension(), machine.getBlockPos()), getUUID());
        }
        setDroneState(State.SEEK);
        approach(server, machine.getBlockPos());
    }

    private void approach(ServerLevel server, BlockPos machinePos) {
        face = freeFace(server, machinePos);
        if (face == null) {
            return;
        }
        Vec3 spot = attachPoint(machinePos, face);
        if (position().distanceToSqr(spot) < 1.2) {
            setDroneState(State.ATTACHED);
            moveTo(spot.x, spot.y, spot.z, face.getOpposite().toYRot(), 0.0F);
            setDeltaMovement(Vec3.ZERO);
            playSound(DroneContent.sound("saboteur", "attach"), 1.0F, 1.0F);
            return;
        }
        getNavigation().moveTo(spot.x, spot.y, spot.z, 1.2);
        if (getNavigation().isDone()) {
            getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 1.2);
        }
    }

    private Direction freeFace(ServerLevel server, BlockPos machinePos) {
        Direction best = null;
        double bestDist = Double.MAX_VALUE;
        for (Direction dir : Direction.values()) {
            if (!server.isEmptyBlock(machinePos.relative(dir))) {
                continue;
            }
            double d = attachPoint(machinePos, dir).distanceToSqr(position());
            if (d < bestDist) {
                best = dir;
                bestDist = d;
            }
        }
        return best;
    }

    private static Vec3 attachPoint(BlockPos pos, Direction dir) {
        Vec3 c = Vec3.atCenterOf(pos);
        return c.add(dir.getStepX() * 0.8, dir.getStepY() * 0.8 - 0.2, dir.getStepZ() * 0.8);
    }

    private boolean mayReach(ServerLevel server, BlockPos pos) {
        return isHacked() || !DroneWards.protectedAt(server, pos);
    }

    private boolean claimFree(ServerLevel server, BlockPos pos) {
        UUID holder = CLAIMS.get(GlobalPos.of(server.dimension(), pos));
        if (holder == null || holder.equals(getUUID())) {
            return true;
        }
        if (!(server.getEntity(holder) instanceof SaboteurEntity other) || !other.isAlive()) {
            CLAIMS.remove(GlobalPos.of(server.dimension(), pos));
            return true;
        }
        return false;
    }

    private void release(ServerLevel server) {
        targetPos().ifPresent(pos -> {
            GlobalPos key = GlobalPos.of(server.dimension(), pos);
            if (getUUID().equals(CLAIMS.get(key))) {
                CLAIMS.remove(key);
            }
        });
    }

    private void tickAttached(ServerLevel server) {
        BlockPos pos = targetPos().orElse(null);
        BlockEntity machine = pos == null ? null : server.getBlockEntity(pos);
        if (machine == null
                || !DroneMachines.isMachine(machine)
                || face == null
                || !server.isEmptyBlock(pos.relative(face))
                || (tickCount % 20 == 0 && !mayReach(server, pos))) {
            release(server);
            setDroneState(State.SEEK);
            setTargetPos(null);
            return;
        }
        CLAIMS.put(GlobalPos.of(server.dimension(), pos), getUUID());
        Vec3 spot = attachPoint(pos, face);
        setPos(spot.x, spot.y, spot.z);
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
        if (!isHacked()) {
            if (--pausedCheck <= 0) {
                pausedCheck = 20;
                paused = DroneClaims.pausedForOfflineTeam(server, pos);
            }
            if (paused) {
                return;
            }
            if (tickCount % 5 == 0) {
                MachineLeases.renew(
                        server,
                        pos,
                        MachineLeases.Kind.SKIP,
                        Math.min(0.95, DroneConfig.SABOTEUR_SKIP_TICK_CHANCE.get() * scale()));
            }
        }
        switch (effect()) {
            case ENERGY -> {
                long max = DroneMachines.maxInput(machine);
                if (isHacked()) {
                    if (buffer < 0) {
                        buffer = (long) (DroneConfig.SABOTEUR_ENERGY_BUFFER.get() * scale());
                    }
                    if (buffer > 0) {
                        buffer -= DroneMachines.insert(machine, Math.min(buffer, max), DroneMachines.tier(machine));
                    }
                } else {
                    DroneMachines.drain(machine, (long)
                            Math.ceil(max * Math.min(0.9, DroneConfig.SABOTEUR_DRAIN_FRACTION.get() * scale())));
                }
            }
            case SPEED -> {
                if (tickCount % 5 == 0) {
                    MachineLeases.renew(
                            server,
                            pos,
                            MachineLeases.Kind.SPEED,
                            isHacked()
                                    ? DroneConfig.SABOTEUR_HELPER_SPEED_MULTIPLIER.get() * scale()
                                    : DroneConfig.SABOTEUR_SPEED_MULTIPLIER.get() / scale());
                }
            }
            case OUTPUT -> {
                if (isHacked()) {
                    if (tickCount % 5 == 0) {
                        MachineLeases.renew(
                                server,
                                pos,
                                MachineLeases.Kind.EXTRA_OUTPUT,
                                Math.min(1.0, DroneConfig.SABOTEUR_EXTRA_OUTPUT_CHANCE.get() * scale()));
                    }
                } else if (tickCount % Math.max(1, (int) (DroneConfig.SABOTEUR_STEAL_INTERVAL.get() / scale())) == 0) {
                    steal(machine);
                }
            }
            case VOLTAGE -> {
                if (buffer < 0) {
                    buffer = (long) (DroneConfig.SABOTEUR_ENERGY_BUFFER.get() * scale());
                }
                aztech.modern_industrialization.api.energy.CableTier installed = DroneMachines.tier(machine);
                aztech.modern_industrialization.api.energy.CableTier boosted =
                        installed == null ? null : DroneMachines.oneAbove(installed);
                if (buffer > 0 && boosted != null) {
                    MachineLeases.renew(server, pos, MachineLeases.Kind.VOLTAGE, 1.0);
                    buffer -= DroneMachines.insert(machine, Math.min(buffer, boosted.getMaxTransfer()), boosted);
                }
            }
        }
    }

    private void steal(BlockEntity machine) {
        int maxTypes = DroneConfig.SABOTEUR_MAX_STOLEN_TYPES.get();
        for (ConfigurableItemStack slot : DroneMachines.outputs(machine)) {
            if (slot.isResourceBlank() || slot.getAmount() <= 0) {
                continue;
            }
            ItemStack sample = slot.getResource().toStack(1);
            ItemStack held = null;
            for (ItemStack s : stolen) {
                if (ItemStack.isSameItemSameComponents(s, sample)) {
                    held = s;
                    break;
                }
            }
            int room;
            if (held != null) {
                room = held.getMaxStackSize() - held.getCount();
            } else if (stolen.size() < maxTypes) {
                room = sample.getMaxStackSize();
            } else {
                continue;
            }
            int take = (int) Math.min(room, Math.min(slot.getAmount(), sample.getMaxStackSize()));
            if (take <= 0) {
                continue;
            }
            slot.decrement(take);
            if (held != null) {
                held.grow(take);
            } else {
                stolen.add(slot.getResource().toStack(take));
            }
            machine.setChanged();
            return;
        }
    }

    public List<ItemStack> stolen() {
        return stolen;
    }

    private void dropStolen() {
        for (ItemStack stack : stolen) {
            spawnAtLocation(stack.copy());
        }
        stolen.clear();
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        dropStolen();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel server && reason.shouldDestroy()) {
            release(server);
        }
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Effect", (byte) effect().ordinal());
        tag.putLong("Buffer", buffer);
        if (face != null) {
            tag.putByte("Face", (byte) face.get3DDataValue());
        }
        ListTag list = new ListTag();
        for (ItemStack stack : stolen) {
            if (!stack.isEmpty()) {
                list.add(stack.save(registryAccess()));
            }
        }
        tag.put("Stolen", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Effect")) {
            entityData.set(EFFECT, tag.getByte("Effect"));
        }
        buffer = tag.contains("Buffer") ? tag.getLong("Buffer") : -1;
        face = tag.contains("Face") ? Direction.from3DDataValue(tag.getByte("Face")) : null;
        stolen.clear();
        for (Tag t : tag.getList("Stolen", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registryAccess(), t).ifPresent(stolen::add);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return DroneContent.sound("saboteur", "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DroneContent.sound("saboteur", "hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DroneContent.sound("saboteur", "death");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(DEATH);
            }
            if (droneState() == State.ATTACHED) {
                return state.setAndContinue(state.getController().getCurrentRawAnimation() == FLY ? ATTACH : DRAIN);
            }
            return state.setAndContinue(FLY);
        }));
    }
}
