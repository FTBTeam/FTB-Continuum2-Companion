package dev.ftb.mods.ftbcontinuum2companion.variant;

import com.mojang.authlib.properties.Property;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class MultidimensionalVariant extends PathfinderMob {
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(MultidimensionalVariant.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> OWNER_NAME =
            SynchedEntityData.defineId(MultidimensionalVariant.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> SKIN_VALUE =
            SynchedEntityData.defineId(MultidimensionalVariant.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> SKIN_SIGNATURE =
            SynchedEntityData.defineId(MultidimensionalVariant.class, EntityDataSerializers.STRING);
    private static final double TRADE_RANGE_SQR = 8.0 * 8.0;

    private String shop = "";
    private int lifetime = 20 * 180;

    @Nullable
    private UUID viewer;

    public MultidimensionalVariant(EntityType<? extends MultidimensionalVariant> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setInvulnerable(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    public void setup(ServerPlayer owner, String shop, int lifetime) {
        this.shop = shop;
        this.lifetime = lifetime;
        entityData.set(OWNER, Optional.of(owner.getUUID()));
        entityData.set(OWNER_NAME, owner.getGameProfile().getName());
        owner.getGameProfile().getProperties().get("textures").stream()
                .findFirst()
                .ifPresent(this::setSkin);
        setCustomName(Component.translatable("entity.continuum2.multidimensional_variant.named", owner.getName()));
        setCustomNameVisible(true);
    }

    private void setSkin(Property textures) {
        entityData.set(SKIN_VALUE, textures.value());
        entityData.set(SKIN_SIGNATURE, textures.signature() == null ? "" : textures.signature());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty());
        builder.define(OWNER_NAME, "");
        builder.define(SKIN_VALUE, "");
        builder.define(SKIN_SIGNATURE, "");
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10.0F, 1.0F));
    }

    public Optional<UUID> ownerId() {
        return entityData.get(OWNER);
    }

    public String ownerName() {
        return entityData.get(OWNER_NAME);
    }

    public String skinValue() {
        return entityData.get(SKIN_VALUE);
    }

    public String skinSignature() {
        return entityData.get(SKIN_SIGNATURE);
    }

    public boolean isOwnedBy(Player player) {
        return ownerId().map(player.getUUID()::equals).orElse(false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (tickCount >= lifetime) {
            vanish(serverLevel);
            return;
        }
        if (viewer != null) {
            ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(viewer);
            if (player == null) {
                viewer = null;
            } else if (player.level() != level() || player.distanceToSqr(this) > TRADE_RANGE_SQR) {
                VariantShops.closeIfOpen(player);
                viewer = null;
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        if (!isOwnedBy(player)) {
            player.displayClientMessage(Component.translatable("continuum2.variant.not_yours", ownerName()), true);
            return InteractionResult.CONSUME;
        }
        if (VariantShops.open(serverPlayer, shop)) {
            viewer = player.getUUID();
        } else {
            player.displayClientMessage(Component.translatable("continuum2.variant.shop_missing"), true);
        }
        return InteractionResult.CONSUME;
    }

    public void vanish(ServerLevel level) {
        if (viewer != null) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(viewer);
            if (player != null) {
                VariantShops.closeIfOpen(player);
            }
            viewer = null;
        }
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.0, getZ(), 60, 0.3, 0.8, 0.3, 0.05);
        level.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.8F, 1.4F);
        discard();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {}

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }
}
