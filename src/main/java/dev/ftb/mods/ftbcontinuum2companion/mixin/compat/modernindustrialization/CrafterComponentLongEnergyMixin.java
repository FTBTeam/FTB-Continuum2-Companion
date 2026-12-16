package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.machines.components.CrafterComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CrafterComponent.class)
abstract class CrafterComponentLongEnergyMixin {
    @Shadow
    private long usedEnergy;

    @Shadow
    private long recipeEnergy;

    @Shadow
    private long recipeMaxEu;

    @Shadow
    private ResourceLocation delayedActiveRecipe;

    @Inject(method = "readNbt", at = @At("TAIL"))
    private void continuum2$readEnergyAsLong(
            CompoundTag tag, HolderLookup.Provider registries, boolean isUpgradingMachine, CallbackInfo ci) {
        recipeEnergy = tag.getLong("recipeEnergy");
        recipeMaxEu = tag.getLong("recipeMaxEu");
        if (delayedActiveRecipe != null) {
            usedEnergy = tag.getLong("usedEnergy");
        }
    }
}
