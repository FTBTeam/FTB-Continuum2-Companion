package dev.ftb.mods.ftbcontinuum2companion.augment;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AugmentAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, CompanionRegistries.NAMESPACE);

    private static final List<DeferredHolder<Attribute, Attribute>> ALL = new ArrayList<>();

    public static final DeferredHolder<Attribute, Attribute> CRIT_CHANCE = register("crit_chance", 1.0);
    public static final DeferredHolder<Attribute, Attribute> BACKSTAB_DAMAGE = register("backstab_damage", 2.0);
    public static final DeferredHolder<Attribute, Attribute> FIREARM_DAMAGE = register("firearm_damage", 2.0);
    public static final DeferredHolder<Attribute, Attribute> VENOM_CHANCE = register("venom_chance", 1.0);
    public static final DeferredHolder<Attribute, Attribute> RAGE_DAMAGE = register("rage_damage", 1.0);
    public static final DeferredHolder<Attribute, Attribute> FIREARM_STABILITY = register("firearm_stability", 0.9);
    public static final DeferredHolder<Attribute, Attribute> BLOODLUST_HEAL = register("bloodlust_heal", 20.0);
    public static final DeferredHolder<Attribute, Attribute> FIREARM_RELOAD = register("firearm_reload", 2.0);
    public static final DeferredHolder<Attribute, Attribute> RICOCHET_TARGETS = register("ricochet_targets", 4.0);
    public static final DeferredHolder<Attribute, Attribute> ARMOR_PIERCE = register("armor_pierce", 0.5);
    public static final DeferredHolder<Attribute, Attribute> FOOD_EFFICIENCY = register("food_efficiency", 1.0);
    public static final DeferredHolder<Attribute, Attribute> DEBUFF_RESISTANCE = register("debuff_resistance", 0.9);
    public static final DeferredHolder<Attribute, Attribute> ADRENALINE = register("adrenaline", 1.0);
    public static final DeferredHolder<Attribute, Attribute> ARMOR_CARE = register("armor_care", 0.9);
    public static final DeferredHolder<Attribute, Attribute> DAMAGE_RESISTANCE = register("damage_resistance", 0.5);
    public static final DeferredHolder<Attribute, Attribute> SOLAR_CHARGING = register("solar_charging", 1000.0);
    public static final DeferredHolder<Attribute, Attribute> LUNAR_CHARGING = register("lunar_charging", 1000.0);
    public static final DeferredHolder<Attribute, Attribute> KINETIC_CHARGING = register("kinetic_charging", 1000.0);
    public static final DeferredHolder<Attribute, Attribute> OXYGEN_EFFICIENCY = register("oxygen_efficiency", 0.9);
    public static final DeferredHolder<Attribute, Attribute> DEFLECT_CHANCE = register("deflect_chance", 0.5);
    public static final DeferredHolder<Attribute, Attribute> MOUNT_SPEED = register("mount_speed", 1.0);
    public static final DeferredHolder<Attribute, Attribute> STEALTH = register("stealth", 0.9);
    public static final DeferredHolder<Attribute, Attribute> ARCHAEOLOGY_BONUS = register("archaeology_bonus", 1.0);
    public static final DeferredHolder<Attribute, Attribute> EXTRA_JUMPS = register("extra_jumps", 3.0);
    public static final DeferredHolder<Attribute, Attribute> WALL_CLIMB = register("wall_climb", 10.0);
    public static final DeferredHolder<Attribute, Attribute> AIR_DASH = register("air_dash", 3.0);
    public static final DeferredHolder<Attribute, Attribute> TREASURE_CHANCE = register("treasure_chance", 1.0);
    public static final DeferredHolder<Attribute, Attribute> MAGNET_RANGE = register("magnet_range", 16.0);
    public static final DeferredHolder<Attribute, Attribute> CROP_BONUS = register("crop_bonus", 1.0);
    public static final DeferredHolder<Attribute, Attribute> BABY_GROWTH = register("baby_growth", 4.0);
    public static final DeferredHolder<Attribute, Attribute> SQUAT_GROW = register("squat_grow", 1.0);
    public static final DeferredHolder<Attribute, Attribute> TOOL_CARE = register("tool_care", 0.9);
    public static final DeferredHolder<Attribute, Attribute> FORTUNE_BONUS = register("fortune_bonus", 2.0);
    public static final DeferredHolder<Attribute, Attribute> XP_BONUS = register("xp_bonus", 1.0);

    private AugmentAttributes() {}

    private static DeferredHolder<Attribute, Attribute> register(String name, double max) {
        DeferredHolder<Attribute, Attribute> holder = ATTRIBUTES.register(
                name,
                () -> new RangedAttribute("attribute.name." + CompanionRegistries.NAMESPACE + "." + name, 0.0, 0.0, max)
                        .setSyncable(true));
        ALL.add(holder);
        return holder;
    }

    public static void init(IEventBus modBus) {
        ATTRIBUTES.register(modBus);
        modBus.addListener(AugmentAttributes::onModifyAttributes);
    }

    private static void onModifyAttributes(EntityAttributeModificationEvent event) {
        for (DeferredHolder<Attribute, Attribute> holder : ALL) {
            event.add(EntityType.PLAYER, holder);
        }
    }

    public static double value(Player player, Holder<Attribute> attribute) {
        return player.getAttributes().hasAttribute(attribute) ? player.getAttributeValue(attribute) : 0.0;
    }
}
