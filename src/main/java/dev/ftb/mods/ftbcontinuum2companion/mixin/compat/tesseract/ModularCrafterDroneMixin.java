package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.tesseract;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.drone.machine.MachineLeases;
import dev.ftb.mods.ftbcontinuum2companion.drone.machine.ProgressScale;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.AbstractModularCrafterComponent;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.ModularCrafterAccessBehavior;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AbstractModularCrafterComponent.class, remap = false)
abstract class ModularCrafterDroneMixin {
    @Shadow
    @Final
    protected ModularCrafterAccessBehavior behavior;

    @Shadow
    protected long usedEnergy;

    @Shadow
    protected long recipeEnergy;

    @Shadow
    protected Object activeRecipe;

    @Shadow
    protected abstract boolean putOutputs(Object recipe, boolean simulate, boolean toggleLock);

    @Unique
    private final double[] continuum2$carry = new double[1];

    @WrapOperation(
            method = "tickRecipe",
            at =
                    @At(
                            value = "FIELD",
                            target =
                                    "Lnet/swedz/tesseract/neoforge/compat/mi/component/craft/AbstractModularCrafterComponent;usedEnergy:J",
                            opcode = Opcodes.PUTFIELD,
                            ordinal = 0))
    private void continuum2$scaleProgress(
            AbstractModularCrafterComponent<?> instance, long value, Operation<Void> original) {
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
                                    "Lnet/swedz/tesseract/neoforge/compat/mi/component/craft/AbstractModularCrafterComponent;putOutputs(Ljava/lang/Object;ZZ)Z",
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
        if (putOutputs(activeRecipe, true, false)) {
            putOutputs(activeRecipe, false, false);
        }
    }
}
