package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.replication;

import com.buuz135.replication.block.tile.DisintegratorBlockEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = DisintegratorBlockEntity.class, remap = false)
public abstract class DisintegratorExactMatterMixin {
    @WrapOperation(
            method = "onFinish",
            at = @At(value = "INVOKE", target = "Lcom/buuz135/replication/util/NumberUtils;customCeil(D)D"),
            require = 1)
    private double continuum2$exactMatter(double amount, Operation<Double> original) {
        return amount;
    }
}
