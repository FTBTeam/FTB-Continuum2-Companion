package dev.ftb.mods.ftbcontinuum2companion.client.sky;

import dev.ftb.mods.ftbcontinuum2companion.mixin.client.ClientAdvancementsAccessor;
import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.resources.ResourceLocation;

final class DysonSwarmProgress {
    private static final String PREFIX = "main/em_railejector_controller/";
    private static final int REFRESH_TICKS = 40;

    private static long lastRefresh = -REFRESH_TICKS;
    private static float target;
    private static float shown;

    private DysonSwarmProgress() {}

    static float get(long gameTime) {
        if (gameTime < lastRefresh || gameTime - lastRefresh >= REFRESH_TICKS) {
            lastRefresh = gameTime;
            target = read();
        }
        shown += (target - shown) * 0.02F;
        if (Math.abs(target - shown) < 0.001F) {
            shown = target;
        }
        return shown;
    }

    private static float read() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return 0.0F;
        }
        Map<AdvancementHolder, AdvancementProgress> progress =
                ((ClientAdvancementsAccessor) connection.getAdvancements()).continuum2$progress();
        float best = 0.0F;
        for (Map.Entry<AdvancementHolder, AdvancementProgress> entry : progress.entrySet()) {
            ResourceLocation id = entry.getKey().id();
            if (!"dysoncubeproject".equals(id.getNamespace())
                    || !id.getPath().startsWith(PREFIX)
                    || !entry.getValue().isDone()) {
                continue;
            }
            try {
                best = Math.max(best, Integer.parseInt(id.getPath().substring(PREFIX.length())) / 100.0F);
            } catch (NumberFormatException ignored) {
            }
        }
        return Math.min(best, 1.0F);
    }
}
