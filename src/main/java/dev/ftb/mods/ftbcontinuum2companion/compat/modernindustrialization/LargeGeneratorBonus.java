package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.machines.components.FluidItemConsumerComponent;
import java.util.List;
import java.util.Set;
import net.minecraft.world.level.material.Fluid;

public final class LargeGeneratorBonus extends FluidItemConsumerComponent {
    public static final double BONUS = 1.25;
    private static final Set<String> MACHINES = Set.of("large_diesel_generator", "large_steam_turbine");

    private double fraction;

    private LargeGeneratorBonus(FluidItemConsumerComponent base, double baseMultiplier) {
        super(base.maxEuProduction, baseMultiplier * BONUS, base.itemEUProductionMap, base.fluidEUProductionMap, false);
    }

    public static FluidItemConsumerComponent wrap(String machine, FluidItemConsumerComponent base, double multiplier) {
        if (!MACHINES.contains(machine) || base instanceof LargeGeneratorBonus) {
            return base;
        }
        return new LargeGeneratorBonus(base, multiplier);
    }

    @Override
    public long getEuProduction(
            List<ConfigurableFluidStack> fluidInputs,
            List<ConfigurableItemStack> itemInputs,
            long maxEnergyInsertable) {
        long max = Math.min(maxEnergyInsertable, maxEuProduction);
        if (max == 0) {
            return 0;
        }
        if (euBuffer >= max) {
            euBuffer -= max;
            return max;
        }
        long produced = euBuffer;
        euBuffer = 0;
        for (ConfigurableFluidStack stack : fluidInputs) {
            Fluid fluid = stack.getResource().getFluid();
            if (!fluidEUProductionMap.accept(fluid) || stack.getAmount() <= 0) {
                continue;
            }
            double fuelEu = fluidEUProductionMap.getEuProduction(fluid) * euMultiplier;
            long used = Math.min((long) Math.ceil((max - produced - fraction) / fuelEu), stack.getAmount());
            if (used <= 0) {
                continue;
            }
            stack.decrement(used);
            double total = used * fuelEu + fraction;
            long whole = (long) Math.floor(total);
            fraction = total - whole;
            produced += whole;
            if (produced >= max) {
                euBuffer += produced - max;
                return max;
            }
        }
        return produced;
    }
}
