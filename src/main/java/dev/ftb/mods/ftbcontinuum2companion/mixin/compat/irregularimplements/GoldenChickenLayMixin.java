package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.irregularimplements;

import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "dev.aaronhowser.mods.irregular_implements.entity.GoldenChickenEntity", remap = false)
public class GoldenChickenLayMixin {
    @ModifyArg(
            method = "aiStep",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/aaronhowser/mods/irregular_implements/entity/GoldenChickenEntity;spawnAtLocation(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"),
            index = 0,
            require = 1)
    private ItemLike continuum2$layRawGold(ItemLike original) {
        return original == Items.GOLD_INGOT ? Items.RAW_GOLD : original;
    }
}
