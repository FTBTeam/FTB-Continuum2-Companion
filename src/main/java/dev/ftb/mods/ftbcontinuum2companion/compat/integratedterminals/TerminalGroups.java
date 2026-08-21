package dev.ftb.mods.ftbcontinuum2companion.compat.integratedterminals;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.world.item.ItemStack;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TerminalGroups {
    public static final int NO_GROUP = -1;

    private static final String ITEM_CLASS = "org.cyclops.integratedterminals.item.ItemTerminalStoragePortable";
    private static final Logger LOGGER = LoggerFactory.getLogger(TerminalGroups.class);
    private static final AtomicBoolean REPORTED = new AtomicBoolean();

    private static volatile Method getGroupId;
    private static volatile boolean resolved;

    private TerminalGroups() {
    }

    public static int groupIdOf(ItemStack stack) {
        Method method = resolve();
        if (method == null || stack == null || stack.isEmpty()) {
            return NO_GROUP;
        }
        try {
            Object value = method.invoke(null, stack);
            return value instanceof Integer i ? i : NO_GROUP;
        } catch (Exception e) {
            report(e);
            return NO_GROUP;
        }
    }

    private static Method resolve() {
        if (resolved) {
            return getGroupId;
        }
        synchronized (TerminalGroups.class) {
            if (!resolved) {
                try {
                    Class<?> type = Class.forName(ITEM_CLASS);
                    Method method = type.getMethod("getGroupId", ItemStack.class);
                    method.setAccessible(true);
                    getGroupId = method;
                } catch (Exception e) {
                    report(e);
                }
                resolved = true;
            }
        }
        return getGroupId;
    }

    private static void report(Exception e) {
        if (REPORTED.compareAndSet(false, true)) {
            LOGGER.warn("[era] cannot read the group id off a portable storage terminal, "
                + "leaving it ungated", e);
        }
    }
}
