package dev.ftb.mods.ftbcontinuum2companion.compat.simpleweather;

import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import org.slf4j.Logger;

// Required for SimpleWeatherRainShieldMixin, see that class for more details

public final class RainShieldBridge {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String SHIELD_CLASS =
            "dev.aaronhowser.mods.irregular_implements.block_entity.RainShieldBlockEntity";

    private static MethodHandle check;
    private static boolean resolved;

    private RainShieldBridge() {}

    public static boolean isShielded(LevelReader level, BlockPos pos) {
        if (!resolved) {
            resolve();
        }
        if (check == null) {
            return false;
        }
        try {
            return (boolean) check.invokeExact(level, pos);
        } catch (Throwable t) {
            LOGGER.warn("[simpleweather] rain shield check failed, disabling it", t);
            check = null;
            return false;
        }
    }

    private static void resolve() {
        resolved = true;
        try {
            Class<?> shield = Class.forName(SHIELD_CLASS);
            Object companion = shield.getField("Companion").get(null);
            check = MethodHandles.lookup()
                    .findVirtual(
                            companion.getClass(),
                            "chunkIsProtectedFromRain",
                            MethodType.methodType(boolean.class, LevelReader.class, BlockPos.class))
                    .bindTo(companion)
                    .asType(MethodType.methodType(boolean.class, LevelReader.class, BlockPos.class));
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("[simpleweather] could not find Irregular Implements' rain shield check", e);
        }
    }
}
