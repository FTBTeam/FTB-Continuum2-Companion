package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.ae2;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// The first-person pose carries no camera rotation, so the held pointer needs the same yaw correction AE2 gives the GUI
@Mixin(targets = "appeng.client.render.model.MeteoriteCompassBakedModel$FixedRotationModel", remap = false)
public abstract class MeteoriteCompassFirstPersonMixin {
    @ModifyExpressionValue(
            method = "applyTransform",
            at =
                    @At(
                            value = "FIELD",
                            target =
                                    "Lnet/minecraft/world/item/ItemDisplayContext;GUI:Lnet/minecraft/world/item/ItemDisplayContext;"))
    private ItemDisplayContext continuum2$yawInFirstPerson(
            ItemDisplayContext gui, @Local(argsOnly = true) ItemDisplayContext context) {
        return context.firstPerson() ? context : gui;
    }
}
