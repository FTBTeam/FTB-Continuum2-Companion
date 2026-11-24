package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.machines.blockentities.multiblocks.LargeTankMultiblockBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = LargeTankMultiblockBlockEntity.class, remap = false)
public abstract class LargeTankCapacityMixin {
    private static final long CONTINUUM2_BUCKETS_PER_BLOCK = 320L;

    @ModifyConstant(method = "getCapacityFromComponents", constant = @Constant(longValue = 64L), require = 1)
    private static long continuum2$capacity(long original) {
        return CONTINUUM2_BUCKETS_PER_BLOCK;
    }

    @ModifyConstant(method = "getTooltips", constant = @Constant(longValue = 64L), require = 1)
    private long continuum2$tooltip(long original) {
        return CONTINUUM2_BUCKETS_PER_BLOCK;
    }
}
