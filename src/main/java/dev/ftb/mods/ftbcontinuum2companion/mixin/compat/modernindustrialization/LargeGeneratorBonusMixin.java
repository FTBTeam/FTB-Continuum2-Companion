package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.machines.blockentities.multiblocks.GeneratorMultiblockBlockEntity;
import aztech.modern_industrialization.machines.components.FluidItemConsumerComponent;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.LargeGeneratorBonus;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = GeneratorMultiblockBlockEntity.class, remap = false)
public abstract class LargeGeneratorBonusMixin {
    @ModifyVariable(
            method = "<init>",
            at =
                    @At(
                            value = "FIELD",
                            target =
                                    "Laztech/modern_industrialization/machines/blockentities/multiblocks/GeneratorMultiblockBlockEntity;activeShape:Laztech/modern_industrialization/machines/components/ActiveShapeComponent;",
                            opcode = Opcodes.PUTFIELD),
            argsOnly = true,
            require = 1)
    private FluidItemConsumerComponent continuum2$largeGeneratorBonus(
            FluidItemConsumerComponent consumer, @Local(argsOnly = true) String name) {
        return LargeGeneratorBonus.wrap(
                name, consumer, ((FluidItemConsumerAccessor) consumer).continuum2$euMultiplier());
    }
}
