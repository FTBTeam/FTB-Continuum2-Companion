package dev.ftb.mods.ftbcontinuum2companion.incursion;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class IncursionProgress {
    private static final String[] READINGS = {
        "lore/reading_2", "lore/reading_3", "lore/reading_4", "lore/reading_5", "lore/reading_6", "lore/reading_7"
    };

    private IncursionProgress() {}

    public static int readingsBeyondFirst(ServerPlayer player) {
        if (player == null || player.getServer() == null) {
            return 0;
        }
        int count = 0;
        for (String path : READINGS) {
            AdvancementHolder holder =
                    player.getServer().getAdvancements().get(ResourceLocation.fromNamespaceAndPath("ftb", path));
            if (holder != null
                    && player.getAdvancements().getOrStartProgress(holder).isDone()) {
                count++;
            }
        }
        return count;
    }
}
