package dev.ftb.mods.ftbcontinuum2companion.client.variant;

import java.lang.reflect.Method;
import javax.annotation.Nullable;
import net.neoforged.fml.ModList;

public final class ShaderPacks {
    @Nullable
    private static final Method IN_USE = find();

    @Nullable
    private static final Object API = instance();

    private ShaderPacks() {}

    public static boolean inUse() {
        if (IN_USE == null || API == null) {
            return false;
        }
        try {
            return (boolean) IN_USE.invoke(API);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    @Nullable
    private static Method find() {
        if (!ModList.get().isLoaded("iris")) {
            return null;
        }
        try {
            return Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("isShaderPackInUse");
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    @Nullable
    private static Object instance() {
        if (IN_USE == null) {
            return null;
        }
        try {
            return Class.forName("net.irisshaders.iris.api.v0.IrisApi")
                    .getMethod("getInstance")
                    .invoke(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }
}
