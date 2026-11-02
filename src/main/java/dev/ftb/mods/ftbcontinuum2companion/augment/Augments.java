package dev.ftb.mods.ftbcontinuum2companion.augment;

import dev.ftb.mods.ftbcontinuum2companion.mixin.compat.oritech.ModifierAugmentAccessor;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import rearth.oritech.api.attachment.AttachmentApi;
import rearth.oritech.block.entity.augmenter.PlayerAugments;
import rearth.oritech.block.entity.augmenter.api.Augment;
import rearth.oritech.block.entity.augmenter.api.ModifierAugment;

public final class Augments {
    private Augments() {}

    public static Map<ResourceLocation, Augment> all() {
        return PlayerAugments.allAugments;
    }

    @Nullable
    public static Augment byId(ResourceLocation id) {
        return PlayerAugments.allAugments.get(id);
    }

    public static Map<ResourceLocation, Augment.AugmentState> states(Player player) {
        Map<ResourceLocation, Augment.AugmentState> data =
                AttachmentApi.getAttachmentValue((LivingEntity) player, Augment.ACTIVE_AUGMENTS_DATA);
        return data == null ? Map.of() : data;
    }

    public static Augment.AugmentState state(Player player, ResourceLocation id) {
        return states(player).getOrDefault(id, Augment.AugmentState.NOT_INSTALLED);
    }

    public static boolean isInstalled(Player player, ResourceLocation id) {
        return state(player, id) != Augment.AugmentState.NOT_INSTALLED;
    }

    public static boolean isEnabled(Player player, ResourceLocation id) {
        return state(player, id) == Augment.AugmentState.ENABLED;
    }

    public static void setState(Player player, ResourceLocation id, Augment.AugmentState state) {
        Map<ResourceLocation, Augment.AugmentState> data = new HashMap<>(states(player));
        data.put(id, state);
        AttachmentApi.setAttachment((LivingEntity) player, Augment.ACTIVE_AUGMENTS_DATA, data);
    }

    public static boolean isTypeEnabled(Player player, ContinuumAugment.Type type) {
        Map<ResourceLocation, Augment.AugmentState> data = states(player);
        for (Augment augment : PlayerAugments.allAugments.values()) {
            if (augment instanceof ContinuumAugment custom && custom.type() == type && augment.isEnabled(data)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    public static Holder<Attribute> modifierTarget(Augment augment) {
        return augment instanceof ModifierAugment modifier
                ? ((ModifierAugmentAccessor) modifier).continuum2$targetAttribute()
                : null;
    }

    public static boolean isAugmentModifierId(ResourceLocation id) {
        String ns = id.getNamespace();
        String path = id.getPath();
        return (ns.equals("oritech") || ns.equals("ftb"))
                && (path.startsWith("augment/") || path.startsWith("oritech/augment/"));
    }

    public static MutableComponent name(ResourceLocation id) {
        return Component.translatable("oritech.text." + id.getPath().replace('/', '.'));
    }

    public static Component names(Iterable<ResourceLocation> ids) {
        MutableComponent out = Component.empty();
        boolean first = true;
        for (ResourceLocation id : ids) {
            if (!first) {
                out.append(", ");
            }
            out.append(name(id));
            first = false;
        }
        return out;
    }
}
