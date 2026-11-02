package dev.ftb.mods.ftbcontinuum2companion.augment;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class AugmentMovement {
    public static final ResourceLocation EQUESTRIAN_ID =
            ResourceLocation.fromNamespaceAndPath("continuum2", "augment_equestrian");
    public static final int AIR_DASH_COOLDOWN = 60;

    private static final Map<Player, Integer> CLIMB_TICKS = new WeakHashMap<>();
    private static final Map<Player, Integer> SERVER_JUMPS = new WeakHashMap<>();
    private static final Map<Player, Integer> SERVER_DASHES = new WeakHashMap<>();

    private AugmentMovement() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, AugmentMovement::onTick);
        NeoForge.EVENT_BUS.addListener(EntityMountEvent.class, AugmentMovement::onMount);
        NeoForge.EVENT_BUS.addListener(LivingEvent.LivingVisibilityEvent.class, AugmentMovement::onVisibility);
    }

    public static boolean isGrounded(Player player) {
        return player.onGround() || player.isInWater() || player.isInLava() || player.onClimbable();
    }

    public static boolean canWallClimb(Player player) {
        if (!player.horizontalCollision
                || !player.isShiftKeyDown()
                || player.onGround()
                || player.isInWater()
                || player.isInLava()
                || player.isFallFlying()
                || player.isSpectator()
                || player.isPassenger()
                || player.getAbilities().flying) {
            return false;
        }
        double seconds = AugmentAttributes.value(player, AugmentAttributes.WALL_CLIMB);
        return seconds > 0 && climbTicks(player) < seconds * 20.0;
    }

    private static int climbTicks(Player player) {
        synchronized (CLIMB_TICKS) {
            return CLIMB_TICKS.getOrDefault(player, 0);
        }
    }

    private static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        synchronized (CLIMB_TICKS) {
            if (player.onGround() || player.isInWater() || player.isInLava()) {
                CLIMB_TICKS.remove(player);
            } else if (player.horizontalCollision && canWallClimb(player)) {
                CLIMB_TICKS.merge(player, 1, Integer::sum);
            }
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (isGrounded(serverPlayer)) {
            SERVER_JUMPS.remove(serverPlayer);
            SERVER_DASHES.remove(serverPlayer);
        }
        if (serverPlayer.tickCount % 20 == 0) {
            tickMount(serverPlayer);
        }
    }

    public static void onDoubleJump(ServerPlayer player) {
        int allowed = (int) AugmentAttributes.value(player, AugmentAttributes.EXTRA_JUMPS);
        int used = SERVER_JUMPS.getOrDefault(player, 0);
        if (allowed <= 0 || used >= allowed || isGrounded(player)) {
            return;
        }
        SERVER_JUMPS.put(player, used + 1);
        player.resetFallDistance();
    }

    public static void onAirDash(ServerPlayer player) {
        int allowed = (int) AugmentAttributes.value(player, AugmentAttributes.AIR_DASH);
        int used = SERVER_DASHES.getOrDefault(player, 0);
        if (allowed <= 0 || used >= allowed || isGrounded(player)) {
            return;
        }
        if (!AugmentCooldowns.tryUse(player, "air_dash", AIR_DASH_COOLDOWN - 5)) {
            return;
        }
        SERVER_DASHES.put(player, used + 1);
        player.resetFallDistance();
    }

    private static void tickMount(ServerPlayer player) {
        if (!(player.getVehicle() instanceof AbstractHorse horse)) {
            return;
        }
        double bonus = Math.min(0.3, AugmentAttributes.value(player, AugmentAttributes.MOUNT_SPEED));
        if (bonus <= 0 || horse.getControllingPassenger() != player) {
            clearMount(horse);
            return;
        }
        apply(horse.getAttribute(Attributes.MOVEMENT_SPEED), bonus);
        apply(horse.getAttribute(Attributes.JUMP_STRENGTH), bonus / 2.0);
    }

    private static void apply(AttributeInstance instance, double amount) {
        if (instance == null) {
            return;
        }
        AttributeModifier existing = instance.getModifier(EQUESTRIAN_ID);
        if (existing != null && existing.amount() == amount) {
            return;
        }
        instance.addOrUpdateTransientModifier(
                new AttributeModifier(EQUESTRIAN_ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    private static void clearMount(Entity mount) {
        if (mount instanceof AbstractHorse horse) {
            AttributeInstance speed = horse.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.removeModifier(EQUESTRIAN_ID);
            }
            AttributeInstance jump = horse.getAttribute(Attributes.JUMP_STRENGTH);
            if (jump != null) {
                jump.removeModifier(EQUESTRIAN_ID);
            }
        }
    }

    private static void onMount(EntityMountEvent event) {
        if (!event.getLevel().isClientSide() && event.isDismounting() && event.getEntityMounting() instanceof Player) {
            clearMount(event.getEntityBeingMounted());
        }
    }

    private static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(event.getLookingEntity() instanceof Enemy)) {
            return;
        }
        double stealth = Math.min(0.6, AugmentAttributes.value(player, AugmentAttributes.STEALTH));
        if (stealth > 0) {
            event.modifyVisibility(1.0 - stealth);
        }
    }
}
