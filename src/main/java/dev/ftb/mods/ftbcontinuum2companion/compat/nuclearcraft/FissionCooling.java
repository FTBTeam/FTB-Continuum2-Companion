package dev.ftb.mods.ftbcontinuum2companion.compat.nuclearcraft;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public final class FissionCooling {
    public static final double MULTIPLIER = 2.0;

    private static final ResourceLocation MI_REDSTONE = ResourceLocation.fromNamespaceAndPath("modern_industrialization", "molten_redstone");

    private FissionCooling() {}

    public static Fluid redstoneCoolant(Fluid fallback) {
        Fluid fluid = BuiltInRegistries.FLUID.get(MI_REDSTONE);
        return fluid == Fluids.EMPTY ? fallback : fluid;
    }
}
