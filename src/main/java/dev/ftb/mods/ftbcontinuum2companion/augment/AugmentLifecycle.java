package dev.ftb.mods.ftbcontinuum2companion.augment;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import rearth.oritech.block.entity.augmenter.api.Augment;
import rearth.oritech.block.entity.augmenter.api.EffectAugment;

public final class AugmentLifecycle {
    private static final String CONVERSION_KEY = "continuum2.augment_rules_version";
    private static final ResourceLocation FLIGHT = ResourceLocation.fromNamespaceAndPath("oritech", "augment/flight");
    private static final Set<Holder<MobEffect>> NATIVE_EFFECTS =
            Set.of(MobEffects.WATER_BREATHING, MobEffects.INVISIBILITY, MobEffects.NIGHT_VISION);
    private static final int SWEEP_INTERVAL = 200;

    private AugmentLifecycle() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                reconcile(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerRespawnEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                reconcile(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                sweep(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(OnDatapackSyncEvent.class, e -> {
            if (e.getPlayer() != null) {
                reconcile(e.getPlayer());
            } else {
                e.getPlayerList().getPlayers().forEach(AugmentLifecycle::reconcile);
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player && player.tickCount % SWEEP_INTERVAL == 0) {
                sweep(player);
            }
        });
    }

    public static void reconcile(ServerPlayer player) {
        if (Augments.all().isEmpty()) {
            return;
        }
        convert(player);
        enforceExclusivity(player);
        sweep(player);
    }

    private static void convert(ServerPlayer player) {
        AugmentRules.Snapshot rules = AugmentRules.get();
        if (rules.version() <= 0) {
            return;
        }
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) {
            root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        CompoundTag data = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (data.getInt(CONVERSION_KEY) >= rules.version()) {
            return;
        }
        List<ResourceLocation> uninstalled = new ArrayList<>();
        for (ResourceLocation id : rules.retired()) {
            if (Augments.isInstalled(player, id)) {
                Augments.setState(player, id, Augment.AugmentState.NOT_INSTALLED);
                uninstalled.add(id);
                if (id.equals(FLIGHT) && !player.isCreative() && !player.isSpectator()) {
                    player.getAbilities().mayfly = false;
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                }
            }
        }
        data.putInt(CONVERSION_KEY, rules.version());
        if (!uninstalled.isEmpty()) {
            player.sendSystemMessage(Component.translatable("continuum2.augment.retired", Augments.names(uninstalled)));
        }
    }

    private static void enforceExclusivity(ServerPlayer player) {
        AugmentRules.Snapshot rules = AugmentRules.get();
        for (List<ResourceLocation> group : rules.exclusiveInstalled()) {
            boolean kept = false;
            for (ResourceLocation id : group) {
                if (!Augments.isInstalled(player, id)) {
                    continue;
                }
                if (!kept) {
                    kept = true;
                    continue;
                }
                Augment augment = Augments.byId(id);
                if (augment != null) {
                    augment.removeFromPlayer(player);
                } else {
                    Augments.setState(player, id, Augment.AugmentState.NOT_INSTALLED);
                }
            }
        }
        for (List<ResourceLocation> group : rules.exclusiveEnabled()) {
            group.stream()
                    .filter(id -> Augments.isEnabled(player, id))
                    .findFirst()
                    .ifPresent(id -> AugmentGuards.enforceEnabledExclusivity(id, player));
        }
    }

    public static void sweep(Player player) {
        Map<ResourceLocation, Augment> all = Augments.all();
        if (all.isEmpty()) {
            return;
        }
        Map<ResourceLocation, Augment.AugmentState> states = Augments.states(player);
        for (Holder<Attribute> attribute : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) {
                continue;
            }
            List<ResourceLocation> stale = new ArrayList<>();
            for (AttributeModifier modifier : instance.getModifiers()) {
                if (!Augments.isAugmentModifierId(modifier.id())) {
                    continue;
                }
                Augment owner = all.get(modifier.id());
                boolean valid =
                        owner != null && owner.isEnabled(states) && attribute.equals(Augments.modifierTarget(owner));
                if (!valid) {
                    stale.add(modifier.id());
                }
            }
            stale.forEach(instance::removeModifier);
        }
        for (Holder<MobEffect> effect : NATIVE_EFFECTS) {
            MobEffectInstance active = player.getEffect(effect);
            if (active == null || !active.isInfiniteDuration() || !active.isAmbient() || active.isVisible()) {
                continue;
            }
            boolean granted = all.values().stream()
                    .anyMatch(augment -> augment instanceof EffectAugment effectAugment
                            && effectAugment.effectType.equals(effect)
                            && augment.isEnabled(states));
            if (!granted) {
                player.removeEffect(effect);
            }
        }
    }
}
