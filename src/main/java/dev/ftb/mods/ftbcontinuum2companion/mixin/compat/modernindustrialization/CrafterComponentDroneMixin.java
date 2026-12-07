package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.machines.components.CrafterComponent;
import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.drone.machine.MachineLeases;
import dev.ftb.mods.ftbcontinuum2companion.drone.machine.ProgressScale;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CrafterComponent.class)
abstract class CrafterComponentDroneMixin {
    @Shadow
    @Final
    private CrafterComponent.Behavior behavior;

    @Shadow
    private long usedEnergy;

    @Shadow
    private long recipeEnergy;

    @Shadow
    private RecipeHolder<MachineRecipe> activeRecipe;

    @Shadow
    protected abstract boolean putItemOutputs(MachineRecipe recipe, boolean simulate, boolean toggleLock);

    @Shadow
    protected abstract boolean putFluidOutputs(MachineRecipe recipe, boolean simulate, boolean toggleLock);

    @Unique
    private final double[] continuum2$carry = new double[1];

    @WrapOperation(
            method = "tickRecipe",
            at =
                    @At(
                            value = "FIELD",
                            target =
                                    "Laztech/modern_industrialization/machines/components/CrafterComponent;usedEnergy:J",
                            opcode = Opcodes.PUTFIELD,
                            ordinal = 0))
    private void continuum2$scaleProgress(CrafterComponent instance, long value, Operation<Void> original) {
        double speed = MachineLeases.speed(behavior);
        original.call(
                instance, ProgressScale.next(usedEnergy, value - usedEnergy, recipeEnergy, speed, continuum2$carry));
    }

    @Inject(
            method = "tickRecipe",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Laztech/modern_industrialization/machines/components/CrafterComponent;putFluidOutputs(Laztech/modern_industrialization/machines/recipe/MachineRecipe;ZZ)Z",
                            ordinal = 0,
                            shift = At.Shift.AFTER))
    private void continuum2$extraOutputs(CallbackInfoReturnable<Boolean> cir) {
        double chance = MachineLeases.extraChance(behavior);
        if (chance <= 0.0 || activeRecipe == null) {
            return;
        }
        if (behavior.getCrafterWorld().getRandom().nextDouble() >= chance) {
            return;
        }
        MachineRecipe recipe = activeRecipe.value();
        if (putItemOutputs(recipe, true, false) && putFluidOutputs(recipe, true, false)) {
            putItemOutputs(recipe, false, false);
            putFluidOutputs(recipe, false, false);
        }
    }
}
