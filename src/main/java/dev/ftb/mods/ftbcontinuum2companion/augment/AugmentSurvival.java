package dev.ftb.mods.ftbcontinuum2companion.augment;

import dev.ftb.mods.ftbcontinuum2companion.mixin.MobEffectInstanceAccessor;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class AugmentSurvival {
    public static final TagKey<MobEffect> RESILIENCE_EXEMPT = TagKey.create(
            Registries.MOB_EFFECT, ResourceLocation.fromNamespaceAndPath("ftb", "augment_resilience_exempt"));
    public static final TagKey<Item> TOOL_CARE_TOOLS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("ftb", "augment_tool_care"));

    private static final int CHARGE_INTERVAL = 20;
    private static final double KINETIC_MIN_DISTANCE = 3.0;
    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private static final Map<UUID, Vec3> LAST_POSITION = new ConcurrentHashMap<>();

    private AugmentSurvival() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(LivingEntityUseItemEvent.Finish.class, AugmentSurvival::onFinishUsing);
        NeoForge.EVENT_BUS.addListener(MobEffectEvent.Added.class, AugmentSurvival::onEffectAdded);
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, AugmentSurvival::onTick);
        NeoForge.EVENT_BUS.addListener(
                PlayerEvent.PlayerLoggedOutEvent.class,
                e -> LAST_POSITION.remove(e.getEntity().getUUID()));
    }

    private static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        double efficiency = AugmentAttributes.value(player, AugmentAttributes.FOOD_EFFICIENCY);
        if (efficiency <= 0) {
            return;
        }
        FoodProperties food = event.getItem().getFoodProperties(player);
        if (food == null || food.nutrition() <= 0) {
            return;
        }
        int extraNutrition = Math.max(1, Mth.floor(food.nutrition() * efficiency + 0.5));
        float extraSaturation = (float) (food.saturation() * efficiency);
        player.getFoodData()
                .eat(new FoodProperties.Builder()
                        .nutrition(extraNutrition)
                        .saturationModifier(extraSaturation / (2.0F * extraNutrition))
                        .build());
    }

    private static void onEffectAdded(MobEffectEvent.Added event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MobEffectInstance instance = event.getEffectInstance();
        if (instance == null
                || instance.isInfiniteDuration()
                || instance.getEffect().value().getCategory() != MobEffectCategory.HARMFUL
                || instance.getEffect().is(RESILIENCE_EXEMPT)) {
            return;
        }
        double reduction = Math.min(0.5, AugmentAttributes.value(player, AugmentAttributes.DEBUFF_RESISTANCE));
        if (reduction <= 0) {
            return;
        }
        int shortened = Math.max(1, (int) Math.round(instance.getDuration() * (1.0 - reduction)));
        ((MobEffectInstanceAccessor) instance).continuum2$setDuration(shortened);
    }

    private static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % CHARGE_INTERVAL != 0) {
            return;
        }
        int energy = chargeFor(player);
        if (energy > 0) {
            distribute(player, energy);
        }
    }

    private static int chargeFor(ServerPlayer player) {
        double solar = AugmentAttributes.value(player, AugmentAttributes.SOLAR_CHARGING);
        double lunar = AugmentAttributes.value(player, AugmentAttributes.LUNAR_CHARGING);
        double kinetic = AugmentAttributes.value(player, AugmentAttributes.KINETIC_CHARGING);
        double total = 0;
        if (solar > 0 || lunar > 0) {
            Level level = player.level();
            boolean open = level.canSeeSky(BlockPos.containing(player.getEyePosition()));
            if (open && solar > 0 && level.isDay()) {
                total += solar;
            }
            if (open && lunar > 0 && level.isNight()) {
                total += lunar;
            }
        }
        Vec3 now = player.position();
        Vec3 before = LAST_POSITION.put(player.getUUID(), now);
        if (kinetic > 0
                && before != null
                && !player.isPassenger()
                && !player.getAbilities().flying
                && now.subtract(before).horizontalDistance() >= KINETIC_MIN_DISTANCE) {
            total += kinetic;
        }
        return (int) total;
    }

    private static void distribute(ServerPlayer player, int energy) {
        int remaining = energy;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            remaining = charge(player.getItemBySlot(slot), remaining);
        }
        remaining = charge(player.getOffhandItem(), remaining);
        for (int i = 0; i < 9 && remaining > 0; i++) {
            remaining = charge(player.getInventory().getItem(i), remaining);
        }
    }

    private static int charge(ItemStack stack, int energy) {
        if (energy <= 0 || stack.isEmpty()) {
            return energy;
        }
        IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (storage == null || !storage.canReceive()) {
            return energy;
        }
        return energy - storage.receiveEnergy(energy, false);
    }

    public static int adjustDurability(ItemStack stack, int amount, LivingEntity entity) {
        if (amount <= 0 || !(entity instanceof ServerPlayer player)) {
            return amount;
        }
        double chance = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (player.getItemBySlot(slot) == stack) {
                chance = AugmentAttributes.value(player, AugmentAttributes.ARMOR_CARE);
                break;
            }
        }
        if (chance == 0 && player.getMainHandItem() == stack && stack.is(TOOL_CARE_TOOLS)) {
            chance = AugmentAttributes.value(player, AugmentAttributes.TOOL_CARE);
        }
        chance = Math.min(0.5, chance);
        if (chance <= 0) {
            return amount;
        }
        int kept = 0;
        for (int i = 0; i < amount; i++) {
            if (player.getRandom().nextDouble() >= chance) {
                kept++;
            }
        }
        return kept;
    }
}
