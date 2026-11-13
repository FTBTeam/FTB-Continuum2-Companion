package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.archiesdinomod;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = KeyMapping.class, priority = 1100)
public abstract class KeyMappingModifierMixin {
    @Shadow
    @Final
    private static Map<String, KeyMapping> ALL;

    @WrapMethod(method = "click")
    private static void continuum2$clickRespectsModifiers(InputConstants.Key key, Operation<Void> original) {
        List<KeyMapping> bound = continuum2$boundTo(key);
        Map<KeyMapping, Integer> before = new IdentityHashMap<>();
        for (KeyMapping mapping : bound) {
            before.put(mapping, ((KeyMappingClickAccessor) mapping).continuum2$getClickCount());
        }
        original.call(key);
        for (KeyMapping mapping : bound) {
            if (!continuum2$shouldFire(mapping, bound)) {
                ((KeyMappingClickAccessor) mapping).continuum2$setClickCount(before.get(mapping));
            }
        }
    }

    @WrapMethod(method = "set")
    private static void continuum2$holdRespectsModifiers(
            InputConstants.Key key, boolean held, Operation<Void> original) {
        original.call(key, held);
        if (!held) {
            return;
        }
        List<KeyMapping> bound = continuum2$boundTo(key);
        for (KeyMapping mapping : bound) {
            if (!continuum2$shouldFire(mapping, bound)) {
                mapping.setDown(false);
            }
        }
    }

    @Unique
    private static List<KeyMapping> continuum2$boundTo(InputConstants.Key key) {
        List<KeyMapping> bound = new ArrayList<>();
        for (KeyMapping mapping : ALL.values()) {
            if (mapping.getKey().equals(key)) {
                bound.add(mapping);
            }
        }
        return bound;
    }

    @Unique
    private static boolean continuum2$shouldFire(KeyMapping mapping, List<KeyMapping> bound) {
        KeyModifier modifier = mapping.getKeyModifier();
        if (modifier != KeyModifier.NONE) {
            return modifier.isActive(mapping.getKeyConflictContext());
        }
        for (KeyMapping other : bound) {
            KeyModifier otherModifier = other.getKeyModifier();
            if (other != mapping
                    && otherModifier != KeyModifier.NONE
                    && otherModifier.isActive(other.getKeyConflictContext())) {
                return false;
            }
        }
        return true;
    }
}
