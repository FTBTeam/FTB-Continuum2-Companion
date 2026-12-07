package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.replication;

import com.buuz135.replication.calculation.MatterValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "com.buuz135.replication.client.MatterTooltipClientComponent", remap = false)
public abstract class MatterTooltipExactValueMixin {
    @Unique
    private static final DecimalFormat continuum2$TENS =
            new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.ROOT));

    @Unique
    private static final DecimalFormat continuum2$UNITS =
            new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));

    @Unique
    private static final DecimalFormat continuum2$FRACTIONS =
            new DecimalFormat("0.####", DecimalFormatSymbols.getInstance(Locale.ROOT));

    @Unique
    private static String continuum2$format(double amount) {
        if (amount >= 10) {
            return continuum2$TENS.format(amount);
        }
        return amount >= 1 ? continuum2$UNITS.format(amount) : continuum2$FRACTIONS.format(amount);
    }

    @ModifyVariable(
            method = "renderInformationPill",
            at = @At(value = "STORE", ordinal = 0),
            name = "numberLength",
            require = 1)
    private int continuum2$exactNumberLength(
            int numberLength, MatterValue instance, GuiGraphics guiGraphics, int x, int y) {
        return instance.getAmount() < 1000
                ? continuum2$format(instance.getAmount()).length()
                : numberLength;
    }

    @WrapOperation(
            method = "renderInformationPill",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/buuz135/replication/util/NumberUtils;getFormatedBigNumber(D)Ljava/lang/String;"),
            require = 1)
    private String continuum2$exactNumber(double amount, Operation<String> original) {
        return amount < 1000 ? continuum2$format(amount) : original.call(amount);
    }
}
