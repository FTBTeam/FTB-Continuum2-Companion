package dev.ftb.mods.ftbcontinuum2companion.augment;

import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

public final class AugmentCombat {
    public static final TagKey<DamageType> FIREARM =
            TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("ftb", "augment_firearm"));

    private static final double BACKSTAB_DOT = -0.5;
    private static final float RAGE_THRESHOLD = 0.35F;
    private static final float RESISTANCE_CAP = 0.10F;
    private static final float DEFLECT_RETURN = 0.5F;
    private static final float RICOCHET_FRACTION = 0.5F;
    private static final double RICOCHET_RANGE = 6.0;
    private static final int VENOM_TICKS = 80;
    private static final int BLOODLUST_COOLDOWN = 100;
    private static final float ADRENALINE_THRESHOLD = 0.25F;
    private static final int ADRENALINE_COOLDOWN = 1200;

    private static final ThreadLocal<Boolean> PROC = ThreadLocal.withInitial(() -> false);

    private AugmentCombat() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(CriticalHitEvent.class, AugmentCombat::onCritical);
        NeoForge.EVENT_BUS.addListener(LivingIncomingDamageEvent.class, AugmentCombat::onIncoming);
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, AugmentCombat::onDamaged);
        NeoForge.EVENT_BUS.addListener(LivingDeathEvent.class, AugmentCombat::onDeath);
    }

    public static boolean inProc() {
        return PROC.get();
    }

    private static boolean isMelee(DamageSource source, ServerPlayer player) {
        return source.getDirectEntity() == player
                && (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK));
    }

    private static void onCritical(CriticalHitEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isVanillaCritical()) {
            return;
        }
        double chance = AugmentAttributes.value(player, AugmentAttributes.CRIT_CHANCE);
        if (chance > 0 && player.getRandom().nextDouble() < chance) {
            event.setCriticalHit(true);
            event.setDamageMultiplier(event.getVanillaMultiplier());
        }
    }

    private static void onIncoming(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        LivingEntity target = event.getEntity();
        if (source.getEntity() instanceof ServerPlayer attacker && attacker != target && !PROC.get()) {
            outgoing(event, attacker, target, source);
        }
        if (target instanceof ServerPlayer victim && !event.isCanceled()) {
            incoming(event, victim, source);
        }
    }

    private static void outgoing(
            LivingIncomingDamageEvent event, ServerPlayer attacker, LivingEntity target, DamageSource source) {
        float multiplier = 1.0F;
        if (isMelee(source, attacker)) {
            double backstab = AugmentAttributes.value(attacker, AugmentAttributes.BACKSTAB_DAMAGE);
            if (backstab > 0 && isBehind(attacker, target)) {
                multiplier += (float) backstab;
            }
            double rage = AugmentAttributes.value(attacker, AugmentAttributes.RAGE_DAMAGE);
            if (rage > 0 && attacker.getHealth() <= attacker.getMaxHealth() * RAGE_THRESHOLD) {
                multiplier += (float) rage;
            }
            double venom = AugmentAttributes.value(attacker, AugmentAttributes.VENOM_CHANCE);
            if (venom > 0 && attacker.getRandom().nextDouble() < venom) {
                target.addEffect(new MobEffectInstance(MobEffects.POISON, VENOM_TICKS, 0), attacker);
            }
            double pierce = Math.min(0.5, AugmentAttributes.value(attacker, AugmentAttributes.ARMOR_PIERCE));
            if (pierce > 0) {
                float keep = (float) (1.0 - pierce);
                event.getContainer()
                        .addModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> reduction * keep);
            }
        } else if (source.is(FIREARM)) {
            multiplier += (float) AugmentAttributes.value(attacker, AugmentAttributes.FIREARM_DAMAGE);
        }
        if (multiplier != 1.0F) {
            event.setAmount(event.getAmount() * multiplier);
        }
    }

    private static boolean isBehind(ServerPlayer attacker, LivingEntity target) {
        Vec3 facing = target.getViewVector(1.0F).multiply(1, 0, 1);
        Vec3 toAttacker = attacker.position().subtract(target.position()).multiply(1, 0, 1);
        if (facing.lengthSqr() < 1.0E-6 || toAttacker.lengthSqr() < 1.0E-6) {
            return false;
        }
        return facing.normalize().dot(toAttacker.normalize()) < BACKSTAB_DOT;
    }

    private static void incoming(LivingIncomingDamageEvent event, ServerPlayer victim, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (!PROC.get()
                && source.getEntity() instanceof LivingEntity attacker
                && source.getDirectEntity() == attacker
                && attacker != victim
                && !source.is(DamageTypes.THORNS)) {
            double deflect = AugmentAttributes.value(victim, AugmentAttributes.DEFLECT_CHANCE);
            if (deflect > 0 && victim.getRandom().nextDouble() < deflect) {
                float reflected = event.getAmount() * DEFLECT_RETURN;
                event.setCanceled(true);
                PROC.set(true);
                try {
                    attacker.hurt(victim.damageSources().thorns(victim), reflected);
                } finally {
                    PROC.set(false);
                }
                return;
            }
        }
        float resistance =
                (float) Math.min(RESISTANCE_CAP, AugmentAttributes.value(victim, AugmentAttributes.DAMAGE_RESISTANCE));
        if (resistance > 0) {
            event.setAmount(event.getAmount() * (1.0F - resistance));
        }
    }

    private static void onDamaged(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (source.getEntity() instanceof ServerPlayer attacker
                && source.is(FIREARM)
                && !PROC.get()
                && event.getNewDamage() > 0) {
            ricochet(attacker, event.getEntity(), source, event.getNewDamage());
        }
        if (event.getEntity() instanceof ServerPlayer victim && victim.isAlive()) {
            adrenaline(victim);
        }
    }

    private static void ricochet(ServerPlayer attacker, LivingEntity hit, DamageSource source, float damage) {
        int targets = (int) AugmentAttributes.value(attacker, AugmentAttributes.RICOCHET_TARGETS);
        if (targets <= 0) {
            return;
        }
        List<LivingEntity> candidates = hit
                .level()
                .getEntitiesOfClass(
                        LivingEntity.class,
                        hit.getBoundingBox().inflate(RICOCHET_RANGE),
                        candidate -> candidate != hit
                                && AugmentTargets.isHostile(attacker, candidate)
                                && hit.hasLineOfSight(candidate))
                .stream()
                .sorted(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(hit)))
                .limit(targets)
                .toList();
        if (candidates.isEmpty()) {
            return;
        }
        PROC.set(true);
        try {
            for (LivingEntity candidate : candidates) {
                candidate.hurt(source, damage * RICOCHET_FRACTION);
            }
        } finally {
            PROC.set(false);
        }
    }

    private static void adrenaline(ServerPlayer player) {
        if (AugmentAttributes.value(player, AugmentAttributes.ADRENALINE) <= 0
                || player.getHealth() >= player.getMaxHealth() * ADRENALINE_THRESHOLD
                || !AugmentCooldowns.tryUse(player, "adrenaline", ADRENALINE_COOLDOWN)) {
            return;
        }
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 0));
    }

    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)
                || !(event.getEntity() instanceof Enemy)
                || !killer.isAlive()) {
            return;
        }
        double heal = AugmentAttributes.value(killer, AugmentAttributes.BLOODLUST_HEAL);
        if (heal > 0 && AugmentCooldowns.tryUse(killer, "bloodlust", BLOODLUST_COOLDOWN)) {
            killer.heal((float) heal);
        }
    }
}
