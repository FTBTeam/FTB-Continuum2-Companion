package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.MIFluids;

public final class ContinuumFluids {
    private ContinuumFluids() {}

    public static void register() {
        MIFluids.fluid("Atomically Stable Diesel", "atomically_stable_diesel", 0xFF3FD0C0, 240);
        MIFluids.fluid("Nitro Diesel", "nitro_diesel", 0xFFD43CF0, 240);
        MIFluids.fluid("Hydrazine", "hydrazine", 0xFFB8E4F0, 240);
    }
}
