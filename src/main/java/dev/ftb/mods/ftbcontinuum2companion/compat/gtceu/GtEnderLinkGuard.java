package dev.ftb.mods.ftbcontinuum2companion.compat.gtceu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.annotation.Nullable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GtEnderLinkGuard {
    private static final Logger LOGGER = LoggerFactory.getLogger(GtEnderLinkGuard.class);
    private static final Map<Class<?>, Field> COVER_FIELDS = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Method> GET_ENTRY = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Method> SET_ENTRY = new ConcurrentHashMap<>();
    private static final AtomicBoolean REPORTED = new AtomicBoolean();

    private GtEnderLinkGuard() {
    }

    public static boolean hasVirtualEntry(Object widget) {
        try {
            Object cover = coverOf(widget);
            if (cover == null) {
                return false;
            }
            if (entryOf(cover) != null) {
                return true;
            }
            createEntry(cover);
            return entryOf(cover) != null;
        } catch (Exception e) {
            report(e);
            return false;
        }
    }

    @Nullable
    private static Object coverOf(Object widget) throws Exception {
        Field field = COVER_FIELDS.computeIfAbsent(widget.getClass(),
            type -> findField(type, "cover"));
        return field == null ? null : field.get(widget);
    }

    @Nullable
    private static Object entryOf(Object cover) throws Exception {
        Method method = GET_ENTRY.computeIfAbsent(cover.getClass(),
            type -> findMethod(type, "getEntry"));
        return method == null ? null : method.invoke(cover);
    }

    private static void createEntry(Object cover) {
        Method method = SET_ENTRY.computeIfAbsent(cover.getClass(),
            type -> findMethod(type, "setVirtualEntry"));
        if (method == null) {
            return;
        }
        try {
            method.invoke(cover);
        } catch (Exception e) {
            LOGGER.debug("[gtceu] could not create a virtual entry for an ender link cover", e);
        }
    }

    @Nullable
    private static Field findField(Class<?> type, String name) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field field = c.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
            } catch (Exception e) {
                report(e);
                return null;
            }
        }
        return null;
    }

    @Nullable
    private static Method findMethod(Class<?> type, String name) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Method method = c.getDeclaredMethod(name);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException ignored) {
            } catch (Exception e) {
                report(e);
                return null;
            }
        }
        return null;
    }

    private static void report(Exception e) {
        if (REPORTED.compareAndSet(false, true)) {
            LOGGER.warn("[gtceu] cannot inspect an ender link cover's virtual entry; "
                + "its configurator will open empty instead of crashing", e);
        }
    }
}
