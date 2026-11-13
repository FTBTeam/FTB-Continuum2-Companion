package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.excessiveutilities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.aaronhowser.mods.excessive_utilities.item.ReversingHoeItem", remap = false)
public abstract class ReversingHoeAreaMixin {
    @Unique
    private static final int CONTINUUM2$RADIUS = 1;

    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void continuum2$reverseCropArea(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        Level level = context.getLevel();
        BlockPos origin = context.getClickedPos();
        if (continuum2$age(level.getBlockState(origin)) == null) {
            return;
        }
        boolean changed = false;
        for (int dx = -CONTINUUM2$RADIUS; dx <= CONTINUUM2$RADIUS; dx++) {
            for (int dz = -CONTINUUM2$RADIUS; dz <= CONTINUUM2$RADIUS; dz++) {
                BlockPos pos = origin.offset(dx, 0, dz);
                BlockState state = level.getBlockState(pos);
                IntegerProperty age = continuum2$age(state);
                if (age == null) {
                    continue;
                }
                int younger = state.getValue(age) - 1;
                if (age.getPossibleValues().contains(younger)) {
                    level.setBlockAndUpdate(pos, state.setValue(age, younger));
                    changed = true;
                }
            }
        }
        if (changed) {
            cir.setReturnValue(InteractionResult.sidedSuccess(level.isClientSide));
        }
    }

    @Unique
    private static @Nullable IntegerProperty continuum2$age(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if ("age".equals(property.getName()) && property instanceof IntegerProperty integer) {
                return integer;
            }
        }
        return null;
    }
}
