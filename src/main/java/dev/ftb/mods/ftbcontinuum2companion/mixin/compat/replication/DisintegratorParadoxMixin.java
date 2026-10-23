package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.replication;

import com.buuz135.replication.block.tile.DisintegratorBlockEntity;
import com.buuz135.replication.calculation.MatterCompound;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.compat.replication.ParadoxMatter;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = DisintegratorBlockEntity.class, remap = false)
public abstract class DisintegratorParadoxMixin {
    @WrapOperation(
            method = "onFinish",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/buuz135/replication/calculation/ReplicationCalculation;getMatterCompound(Lnet/minecraft/world/item/ItemStack;)Lcom/buuz135/replication/calculation/MatterCompound;"))
    private MatterCompound continuum2$keepParadoxForCapsules(ItemStack stack, Operation<MatterCompound> original) {
        return ParadoxMatter.forDisintegration(stack, original.call(stack));
    }
}
