package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.replication;

import com.buuz135.replication.block.tile.ReplicatorBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ReplicatorBlockEntity.class, remap = false)
public abstract class ReplicatorNoFailureMixin {
    @ModifyReturnValue(method = "getFailureChance", at = @At("RETURN"), require = 1)
    private int continuum2$noFailure(int chance) {
        return 0;
    }
}
