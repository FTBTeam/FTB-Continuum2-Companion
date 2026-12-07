package dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace;

import java.util.UUID;

public interface TeamSpaceStore {
    void continuum2$move(UUID from, UUID to);

    default void continuum2$reset(UUID owner) {}

    default int continuum2$slot(UUID owner) {
        return -1;
    }

    default void continuum2$swap(UUID player, UUID team) {}
}
