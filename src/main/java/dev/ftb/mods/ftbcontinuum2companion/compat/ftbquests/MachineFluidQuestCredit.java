package dev.ftb.mods.ftbcontinuum2companion.compat.ftbquests;

import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;

public final class MachineFluidQuestCredit {
    private static Boolean questsLoaded;

    private MachineFluidQuestCredit() {}

    public static void credit(
            @Nullable ServerLevel level, @Nullable UUID owner, List<MachineRecipe.FluidOutput> outputs) {
        if (level == null || owner == null || outputs.isEmpty()) {
            return;
        }
        if (questsLoaded == null) {
            questsLoaded = ModList.get().isLoaded("ftbquests") && ModList.get().isLoaded("ftbteams");
        }
        if (questsLoaded) {
            FluidTaskProgress.credit(level, owner, outputs);
        }
    }
}
