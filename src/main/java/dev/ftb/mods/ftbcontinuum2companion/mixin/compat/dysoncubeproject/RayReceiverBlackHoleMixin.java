package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.dysoncubeproject;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "com.buuz135.dysoncubeproject.block.tile.RayReceiverBlockEntity", remap = false)
public abstract class RayReceiverBlackHoleMixin {
    private static final ResourceLocation FUTURE_HUB_EFFECTS =
            ResourceLocation.fromNamespaceAndPath("continuum2", "future_hub");

    @Redirect(
            method = "serverTick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isDay()Z"),
            require = 1)
    private boolean continuum2$blackHoleNeverSets(Level level) {
        return FUTURE_HUB_EFFECTS.equals(level.dimensionType().effectsLocation()) || level.isDay();
    }
}
