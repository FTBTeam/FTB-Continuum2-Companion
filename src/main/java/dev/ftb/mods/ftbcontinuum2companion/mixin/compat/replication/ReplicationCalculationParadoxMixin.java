package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.replication;

import com.buuz135.replication.calculation.MatterCompound;
import com.buuz135.replication.calculation.ReplicationCalculation;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ftb.mods.ftbcontinuum2companion.compat.replication.ParadoxMatter;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ReplicationCalculation.class, remap = false)
public abstract class ReplicationCalculationParadoxMixin {
    @ModifyReturnValue(
            method =
                    "getMatterCompound(Lnet/minecraft/world/item/ItemStack;ILjava/util/Set;Ljava/util/Set;ZLcom/buuz135/replication/calculation/MatterCompound;)Lcom/buuz135/replication/calculation/MatterCompound;",
            at = @At("RETURN"))
    private static MatterCompound continuum2$paradoxIsNeverInherited(
            MatterCompound compound, @Local(argsOnly = true) ItemStack stack) {
        return ParadoxMatter.withoutInherited(stack, compound);
    }
}
