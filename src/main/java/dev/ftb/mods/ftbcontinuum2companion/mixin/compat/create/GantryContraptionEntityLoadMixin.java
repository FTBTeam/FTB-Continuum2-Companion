package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import com.simibubi.create.content.contraptions.gantry.GantryContraptionEntity;
import dev.ftb.mods.ftbcontinuum2companion.compat.create.ContraptionLoad;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GantryContraptionEntity.class, remap = false)
public abstract class GantryContraptionEntityLoadMixin {
    @Unique
    private BlockPos continuum2$chargedShaft;

    @Inject(method = "tickContraption", at = @At("RETURN"))
    private void continuum2$chargeShaft(CallbackInfo ci) {
        continuum2$chargedShaft =
                ContraptionLoad.chargeGantryShaft((GantryContraptionEntity) (Object) this, continuum2$chargedShaft);
    }
}
