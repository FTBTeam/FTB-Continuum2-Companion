package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

public final class LostCitiesLocks {
    public static final ReentrantLock GENERATION = new ReentrantLock();
    public static final ThreadLocal<List<Runnable>> TODO_DRAIN = new ThreadLocal<>();

    private LostCitiesLocks() {
    }
}
