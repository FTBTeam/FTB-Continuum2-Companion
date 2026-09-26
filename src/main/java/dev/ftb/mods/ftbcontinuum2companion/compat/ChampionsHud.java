package dev.ftb.mods.ftbcontinuum2companion.compat;

import java.lang.reflect.Field;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ChampionsHud {
    private static final Logger LOGGER = LoggerFactory.getLogger(ChampionsHud.class);

    private static Field isRendering;
    private static boolean resolved;

    private ChampionsHud() {}

    public static boolean isShowingBar() {
        Field field = field();
        if (field == null) {
            return false;
        }
        try {
            return field.getBoolean(null);
        } catch (IllegalAccessException e) {
            return false;
        }
    }

    private static Field field() {
        if (!resolved) {
            resolved = true;
            if (ModList.get().isLoaded("champions")) {
                try {
                    isRendering = Class.forName("top.theillusivec4.champions.common.client.ChampionsOverlay")
                            .getField("isRendering");
                } catch (ReflectiveOperationException e) {
                    LOGGER.warn(
                            "[champions] no ChampionsOverlay.isRendering field on this build; "
                                    + "Jade will not be suppressed for champion mobs",
                            e);
                }
            }
        }
        return isRendering;
    }
}
