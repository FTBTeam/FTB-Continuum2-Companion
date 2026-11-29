package dev.ftb.mods.ftbcontinuum2companion.drone.corrupted;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.drone.DroneConfig;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CorruptedMobs {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, CompanionRegistries.NAMESPACE);

    public static final Supplier<EntityType<CorruptedCow>> COW = ENTITY_TYPES.register(
            "corrupted_cow",
            () -> EntityType.Builder.of(CorruptedCow::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.4F)
                    .eyeHeight(1.3F)
                    .clientTrackingRange(10)
                    .build(CompanionRegistries.NAMESPACE + ":corrupted_cow"));
    public static final Supplier<EntityType<CorruptedPig>> PIG = ENTITY_TYPES.register(
            "corrupted_pig",
            () -> EntityType.Builder.of(CorruptedPig::new, MobCategory.CREATURE)
                    .sized(0.9F, 0.9F)
                    .clientTrackingRange(10)
                    .build(CompanionRegistries.NAMESPACE + ":corrupted_pig"));
    public static final Supplier<EntityType<CorruptedSheep>> SHEEP = ENTITY_TYPES.register(
            "corrupted_sheep",
            () -> EntityType.Builder.of(CorruptedSheep::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.3F)
                    .eyeHeight(1.235F)
                    .clientTrackingRange(10)
                    .build(CompanionRegistries.NAMESPACE + ":corrupted_sheep"));
    public static final Supplier<EntityType<CorruptedChicken>> CHICKEN = ENTITY_TYPES.register(
            "corrupted_chicken",
            () -> EntityType.Builder.of(CorruptedChicken::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.7F)
                    .eyeHeight(0.644F)
                    .clientTrackingRange(10)
                    .build(CompanionRegistries.NAMESPACE + ":corrupted_chicken"));

    private CorruptedMobs() {}

    public static void init(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        modBus.addListener(CorruptedMobs::createAttributes);
        NeoForge.EVENT_BUS.addListener(CorruptedMobs::onJoin);
    }

    private static void createAttributes(EntityAttributeCreationEvent event) {
        event.put(
                COW.get(),
                Cow.createAttributes()
                        .add(Attributes.ATTACK_DAMAGE, 3.0)
                        .add(Attributes.FOLLOW_RANGE, 24.0)
                        .build());
        event.put(
                PIG.get(),
                Pig.createAttributes()
                        .add(Attributes.ATTACK_DAMAGE, 3.0)
                        .add(Attributes.FOLLOW_RANGE, 24.0)
                        .build());
        event.put(
                SHEEP.get(),
                Sheep.createAttributes()
                        .add(Attributes.ATTACK_DAMAGE, 3.0)
                        .add(Attributes.FOLLOW_RANGE, 24.0)
                        .build());
        event.put(
                CHICKEN.get(),
                Chicken.createAttributes()
                        .add(Attributes.ATTACK_DAMAGE, 3.0)
                        .add(Attributes.FOLLOW_RANGE, 24.0)
                        .build());
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide()
                && event.getEntity() instanceof Corrupted
                && event.getEntity() instanceof Mob mob) {
            mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(DroneConfig.CORRUPTED_DAMAGE.get());
        }
    }

    private static EntityType<? extends Mob> corruptedOf(EntityType<?> type) {
        Map<EntityType<?>, EntityType<? extends Mob>> map = Map.of(
                EntityType.COW, COW.get(),
                EntityType.PIG, PIG.get(),
                EntityType.SHEEP, SHEEP.get(),
                EntityType.CHICKEN, CHICKEN.get());
        return map.get(type);
    }

    public static boolean canTurn(LivingEntity entity) {
        return !(entity instanceof Corrupted) && corruptedOf(entity.getType()) != null;
    }

    public static void turn(ServerLevel level, LivingEntity host) {
        if (!(host instanceof Mob mob)) {
            return;
        }
        EntityType<? extends Mob> type = corruptedOf(host.getType());
        if (type == null || !EventHooks.canLivingConvert(host, type, timer -> {})) {
            return;
        }
        float fraction = host.getHealth() / host.getMaxHealth();
        Mob turned = mob.convertTo(type, false);
        if (turned == null) {
            return;
        }
        turned.setHealth(Math.max(1.0F, fraction * turned.getMaxHealth()));
        if (mob instanceof Sheep sheep && turned instanceof Sheep corruptedSheep) {
            corruptedSheep.setColor(sheep.getColor());
            corruptedSheep.setSheared(sheep.isSheared());
        }
        turned.setPersistenceRequired();
        EventHooks.onLivingConvert(host, turned);
        level.playSound(
                null, turned.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.HOSTILE, 1.0F, 0.6F);
        level.sendParticles(
                ParticleTypes.SMOKE,
                turned.getX(),
                turned.getY() + turned.getBbHeight() * 0.5,
                turned.getZ(),
                20,
                0.3,
                0.3,
                0.3,
                0.02);
    }
}
