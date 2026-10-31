package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization.MultiblockHighlightInvoker;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MultiblockHighlightShaders {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultiblockHighlightShaders.class);
    private static boolean loggedDefer;
    private static boolean loggedReplay;
    private static boolean loggedCheck;
    private static final Object IRIS_API;
    private static final Method SHADER_PACK_IN_USE;

    @Nullable
    private static RenderLevelStageEvent deferred;

    private static boolean replaying;

    static {
        Object api = null;
        Method inUse = null;
        try {
            Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            api = type.getMethod("getInstance").invoke(null);
            inUse = type.getMethod("isShaderPackInUse");
        } catch (ReflectiveOperationException | LinkageError e) {
            LOGGER.warn("[shaders] Iris API not reachable, MI highlights draw normally", e);
            api = null;
            inUse = null;
        }
        IRIS_API = api;
        SHADER_PACK_IN_USE = inUse;
    }

    private MultiblockHighlightShaders() {}

    public static boolean shouldDefer(RenderLevelStageEvent event) {
        if (replaying || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || !shaderPackInUse()) {
            return false;
        }
        deferred = event;
        if (!loggedDefer) {
            loggedDefer = true;
            LOGGER.info("[shaders] deferring the MI multiblock highlight past the shader pipeline");
        }
        return true;
    }

    public static void replay() {
        RenderLevelStageEvent event = deferred;
        if (event == null) {
            return;
        }
        deferred = null;
        replaying = true;
        if (!loggedReplay) {
            loggedReplay = true;
            LOGGER.info("[shaders] replaying the MI multiblock highlight on the main render target");
        }
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        try {
            MultiblockHighlightInvoker.continuum2$end(event);
        } finally {
            replaying = false;
        }
    }

    private static boolean shaderPackInUse() {
        if (SHADER_PACK_IN_USE == null) {
            return false;
        }
        try {
            boolean inUse = (boolean) SHADER_PACK_IN_USE.invoke(IRIS_API);
            if (!loggedCheck) {
                loggedCheck = true;
                LOGGER.info("[shaders] Iris shader pack in use: {}", inUse);
            }
            return inUse;
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
