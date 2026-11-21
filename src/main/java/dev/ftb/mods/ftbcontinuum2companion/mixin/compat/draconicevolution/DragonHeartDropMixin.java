package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.draconicevolution;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.brandon3055.draconicevolution.handlers.LootEventHandler", remap = false)
public abstract class DragonHeartDropMixin {
    private static final ResourceLocation DRAGON_HEART =
            ResourceLocation.fromNamespaceAndPath("draconicevolution", "dragon_heart");

    @WrapOperation(
            method = "handleDragonDrops",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean continuum2$noDragonHeart(Level level, Entity entity, Operation<Boolean> original) {
        if (entity instanceof ItemEntity item
                && DRAGON_HEART.equals(
                        BuiltInRegistries.ITEM.getKey(item.getItem().getItem()))) {
            return false;
        }
        return original.call(level, entity);
    }
}
