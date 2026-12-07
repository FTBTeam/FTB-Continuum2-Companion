package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.bearing.ClockworkBearingBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ClockworkBearingBlockEntity.class, remap = false)
public interface ClockworkBearingHandsAccessor {
    @Accessor("hourHand")
    ControlledContraptionEntity continuum2$hourHand();

    @Accessor("minuteHand")
    ControlledContraptionEntity continuum2$minuteHand();
}
