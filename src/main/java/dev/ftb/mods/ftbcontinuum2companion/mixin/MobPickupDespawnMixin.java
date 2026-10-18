package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobPickupDespawnMixin extends LivingEntity {
    @Unique
    private static final String CONTINUUM2$PICKED_SLOTS = "continuum2:picked_slots";

    @Unique
    private static final String CONTINUUM2$LEGACY_PICKED_KEY = "picked";

    @Shadow
    private boolean persistenceRequired;

    @Unique
    private int continuum2$pickedSlots;

    protected MobPickupDespawnMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @WrapMethod(method = "setItemSlotAndDropWhenKilled")
    private void continuum2$stayDespawnable(EquipmentSlot slot, ItemStack stack, Operation<Void> original) {
        boolean wasPersistent = persistenceRequired;
        original.call(slot, stack);
        if (wasPersistent || hasCustomName() || !CompanionConfig.letPickupMobsDespawn()) {
            return;
        }
        persistenceRequired = false;
        continuum2$pickedSlots |= continuum2$bit(slot);
    }

    @Inject(method = "setItemSlot", at = @At("HEAD"))
    private void continuum2$forgetPickedSlot(EquipmentSlot slot, ItemStack stack, CallbackInfo ci) {
        continuum2$pickedSlots &= ~continuum2$bit(slot);
    }

    @WrapOperation(
            method = "checkDespawn",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;discard()V"))
    private void continuum2$dropPickedOnDespawn(Mob mob, Operation<Void> original) {
        if (continuum2$pickedSlots != 0 && !level().isClientSide()) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if ((continuum2$pickedSlots & continuum2$bit(slot)) == 0) {
                    continue;
                }
                ItemStack stack = getItemBySlot(slot);
                if (!stack.isEmpty()) {
                    spawnAtLocation(stack);
                    setItemSlot(slot, ItemStack.EMPTY);
                }
            }
            continuum2$pickedSlots = 0;
        }
        original.call(mob);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void continuum2$savePickedSlots(CompoundTag tag, CallbackInfo ci) {
        if (continuum2$pickedSlots == 0) {
            return;
        }
        ListTag slots = new ListTag();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if ((continuum2$pickedSlots & continuum2$bit(slot)) != 0) {
                slots.add(StringTag.valueOf(slot.getName()));
            }
        }
        tag.put(CONTINUUM2$PICKED_SLOTS, slots);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void continuum2$loadPickedSlots(CompoundTag tag, CallbackInfo ci) {
        continuum2$pickedSlots = 0;
        for (Tag entry : tag.getList(CONTINUUM2$PICKED_SLOTS, Tag.TAG_STRING)) {
            try {
                continuum2$pickedSlots |= continuum2$bit(EquipmentSlot.byName(entry.getAsString()));
            } catch (IllegalArgumentException ignored) {
            }
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            continuum2$stripLegacyPickedMarker(slot);
        }
    }

    @Unique
    private void continuum2$stripLegacyPickedMarker(EquipmentSlot slot) {
        ItemStack stack = getItemBySlot(slot);
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(CONTINUUM2$LEGACY_PICKED_KEY)) {
            return;
        }
        CompoundTag copy = data.copyTag();
        copy.remove(CONTINUUM2$LEGACY_PICKED_KEY);
        if (copy.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(copy));
        }
        continuum2$pickedSlots |= continuum2$bit(slot);
    }

    @Unique
    private static int continuum2$bit(EquipmentSlot slot) {
        return 1 << slot.ordinal();
    }
}
