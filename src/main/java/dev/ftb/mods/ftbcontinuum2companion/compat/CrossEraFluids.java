package dev.ftb.mods.ftbcontinuum2companion.compat;

import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

public final class CrossEraFluids {
    public static final TagKey<Fluid> TAG =
            TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("ftb", "cross_era_fluids"));
    public static final String SHARED_ZONE = "modern_future";

    private static final Set<String> SHARED_ERAS = Set.of("modern", "future");

    private CrossEraFluids() {}

    public static boolean allowed(Fluid fluid) {
        return fluid.builtInRegistryHolder().is(TAG);
    }

    public static boolean allowed(FluidStack stack) {
        return !stack.isEmpty() && stack.is(TAG);
    }

    public static boolean sharedEra(@Nullable String era) {
        return era != null && SHARED_ERAS.contains(era);
    }

    public static boolean sharedEra(@Nullable Level level) {
        return sharedEra(EraChecks.eraOf(level));
    }
}
