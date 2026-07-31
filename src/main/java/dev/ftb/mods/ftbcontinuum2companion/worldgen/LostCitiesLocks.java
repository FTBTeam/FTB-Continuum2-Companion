package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import java.util.concurrent.locks.ReentrantLock;

public final class LostCitiesLocks {
    public static final ReentrantLock GENERATION = new ReentrantLock();

    private LostCitiesLocks() {
    }
}
