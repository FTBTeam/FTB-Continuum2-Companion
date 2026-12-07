package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.machines.init.MultiblockHatches;
import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import net.minecraft.resources.ResourceLocation;

public final class ContinuumTiers {
    public static final String IV = "iv";
    public static final long IV_EU = 32768L;
    public static final ResourceLocation IV_HULL =
            ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, "iv_machine_hull");

    private ContinuumTiers() {}

    public static void addTiers() {
        CableTier.addTier(new CableTier(IV, "IV", "Insane Voltage", IV_EU, IV_HULL, false));
    }

    public static void addHatches() {
        MultiblockHatches.registerEnergyHatches(CableTier.getTier(IV));
        FluidLinkHatches.register();
    }
}
