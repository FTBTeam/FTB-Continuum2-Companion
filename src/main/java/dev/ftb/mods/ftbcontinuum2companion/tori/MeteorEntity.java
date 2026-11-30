package dev.ftb.mods.ftbcontinuum2companion.tori;

import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MeteorEntity extends Entity {
    private static final Logger LOGGER = LoggerFactory.getLogger(MeteorEntity.class);
    private static final EntityDataAccessor<ItemStack> ICON =
            SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final int MAX_AGE = 20 * 60;
    static final double GRAVITY = 0.04;
    static final double SPEED = 1.6;

    @Nullable
    private UUID strike;

    @Nullable
    private ResourceLocation recipe;

    public MeteorEntity(EntityType<? extends MeteorEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    void setup(UUID strike, RecipeHolder<MeteorRecipe> holder, Vec3 start, Vec3 velocity) {
        this.strike = strike;
        this.recipe = holder.id();
        entityData.set(ICON, holder.value().icon().copy());
        setPos(start);
        setDeltaMovement(velocity);
    }

    public ItemStack icon() {
        return entityData.get(ICON);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ICON, ItemStack.EMPTY);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position();
        Vec3 motion = getDeltaMovement();
        Vec3 to = from.add(motion);
        if (level().isClientSide()) {
            trail(from);
            setPos(to);
            return;
        }
        BlockHitResult hit =
                level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        if (hit.getType() == HitResult.Type.BLOCK || to.y < level().getMinBuildHeight() || tickCount > MAX_AGE) {
            land(hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : BlockPos.containing(to));
            return;
        }
        setPos(to);
        setDeltaMovement(motion.add(0, -GRAVITY, 0));
    }

    private void trail(Vec3 pos) {
        RandomSource random = level().getRandom();
        for (int i = 0; i < 6; i++) {
            double ox = (random.nextDouble() - 0.5) * 1.2;
            double oy = (random.nextDouble() - 0.5) * 1.2;
            double oz = (random.nextDouble() - 0.5) * 1.2;
            level().addParticle(ParticleTypes.FLAME, pos.x + ox, pos.y + oy, pos.z + oz, 0, 0.05, 0);
            level().addParticle(ParticleTypes.LARGE_SMOKE, pos.x + ox, pos.y + oy + 1, pos.z + oz, 0, 0.02, 0);
        }
        level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y, pos.z, 0, 0, 0);
    }

    private void land(BlockPos pos) {
        ServerLevel level = (ServerLevel) level();
        discard();
        if (strike == null || recipe == null) {
            return;
        }
        MeteorStrikes strikes = MeteorStrikes.get(level.getServer());
        Optional<RecipeHolder<MeteorRecipe>> holder = Tori.meteor(level.getRecipeManager(), recipe);
        if (holder.isPresent()) {
            strikes.land(level, strike, pos, holder.get());
        } else {
            strikes.resolve(level.getServer(), strike, MeteorStrikes.State.DONE);
        }
    }

    static void impact(ServerLevel level, BlockPos pos, RecipeHolder<MeteorRecipe> holder, UUID strike) {
        MeteorRecipe recipe = holder.value();
        Vec3 center = Vec3.atCenterOf(pos);
        if (recipe.explosionPower() > 0) {
            level.explode(null, center.x, center.y, center.z, recipe.explosionPower(), Level.ExplosionInteraction.TNT);
        }
        level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4.0F, 0.6F);
        RandomSource random = RandomSource.create(strike.getLeastSignificantBits());
        int radius = recipe.radius();
        double limit = (radius + 0.5) * (radius + 0.5);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int placed = 0;
        int ores = 0;
        int top = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > limit) {
                        continue;
                    }
                    cursor.setWithOffset(pos, dx, dy, dz);
                    if (!level.isInWorldBounds(cursor)) {
                        continue;
                    }
                    BlockState existing = level.getBlockState(cursor);
                    if (existing.isAir() || existing.canBeReplaced()) {
                        BlockState picked = recipe.pick(random);
                        level.setBlock(cursor, picked, 3);
                        placed++;
                        if (!MeteoricLodeBlockEntity.isFiller(picked)) {
                            ores++;
                        }
                        if (dx == 0 && dz == 0) {
                            top = Math.max(top, dy);
                        }
                    }
                }
            }
        }
        if (recipe.core().isPresent()) {
            boolean lodeCore = recipe.core().get() == Tori.LODE.get();
            BlockPos corePos = lodeCore ? pos.above(top) : pos;
            if (level.isInWorldBounds(corePos)) {
                level.setBlock(corePos, recipe.core().get().defaultBlockState(), 3);
                if (level.getBlockEntity(corePos) instanceof MeteoricLodeBlockEntity lode) {
                    lode.fill(holder.id(), ores * MeteoricLodeBlockEntity.ORE_MULTIPLIER);
                }
            }
        }
        LOGGER.info(
                "[tori] meteor landed at {} in {}, {} blocks placed",
                pos.toShortString(),
                level.dimension().location(),
                placed);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 512 * 512;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
