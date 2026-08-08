package dev.ftb.mods.ftbcontinuum2companion.timevault.data;

import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;

import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TimeVaultStorage extends SavedData {
    public static final String NAME = "continuum2_time_vaults";

    private static final Logger LOGGER = LoggerFactory.getLogger(TimeVaultStorage.class);
    private static final long FLUSH_INTERVAL_MS = 1000L;

    private static final TimeVaultStorage SEALED = new TimeVaultStorage(true);
    private static boolean sealedLogged;

    private static final SavedData.Factory<TimeVaultStorage> FACTORY =
        new SavedData.Factory<>(() -> new TimeVaultStorage(false), TimeVaultStorage::load, null);

    private final boolean sealed;
    private final Map<UUID, TimeVaultPool> pools = new HashMap<>();
    private long lastFlushMs;
    private boolean backedUp;
    private int reconciledGeneration;

    private TimeVaultStorage(boolean sealed) {
        this.sealed = sealed;
    }

    public static TimeVaultStorage get(MinecraftServer server) {
        TimeVaultStorage existing = server.overworld().getDataStorage().get(FACTORY, NAME);
        if (existing != null) {
            existing.reconcileIfStale(server);
            return existing;
        }
        Path file = dataFile(server);
        if (Files.exists(file)) {
            if (!sealedLogged) {
                sealedLogged = true;
                LOGGER.error("[timevault] {} exists but failed to load; all time vaults are SEALED and nothing will be written over it. Fix or restore the file and restart", file);
            }
            return SEALED;
        }
        TimeVaultStorage created = server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
        created.reconcileIfStale(server);
        return created;
    }

    /**
     * Re-derives recorded origin eras whenever the era definitions or item tags have been
     * reloaded. Driven off the era generation counter so a plain {@code /reload} is covered
     * without hooking reload completion.
     */
    private void reconcileIfStale(MinecraftServer server) {
        if (sealed) {
            return;
        }
        int generation = TimeVaultEras.generation();
        if (generation == reconciledGeneration || TimeVaultEras.all().isEmpty()) {
            return;
        }
        reconciledGeneration = generation;
        String earliest = TimeVaultEras.all().stream().findFirst().map(Era::id).orElse(null);
        boolean changed = false;
        for (TimeVaultPool pool : pools.values()) {
            changed |= pool.reconcileEras(
                (recorded, stack) -> TimeVaultEras.minEra(recorded, ItemEraResolver.resolveId(stack)),
                earliest);
        }
        if (changed) {
            LOGGER.info("[timevault] reconciled recorded item eras against era generation {}", generation);
            markChangedAndFlush(server);
        }
    }

    public boolean isSealed() {
        return sealed;
    }

    @Nullable
    public TimeVaultPool pool(UUID teamId) {
        if (sealed) {
            return null;
        }
        return pools.computeIfAbsent(teamId, id -> new TimeVaultPool());
    }

    public Map<UUID, TimeVaultPool> pools() {
        return Map.copyOf(pools);
    }

    /** Like {@link #pool} but never creates an entry, for inspection and orphan recovery. */
    @Nullable
    public TimeVaultPool peekPool(UUID teamId) {
        return sealed ? null : pools.get(teamId);
    }

    public void dropPool(UUID teamId) {
        if (!sealed) {
            pools.remove(teamId);
        }
    }

    public void markChangedAndFlush(MinecraftServer server) {
        if (sealed) {
            return;
        }
        setDirty();
        if (System.currentTimeMillis() - lastFlushMs >= FLUSH_INTERVAL_MS) {
            flush(server);
        }
    }

    public void flush(MinecraftServer server) {
        if (sealed || !isDirty()) {
            return;
        }
        lastFlushMs = System.currentTimeMillis();
        Path file = dataFile(server);
        if (!backedUp) {
            backedUp = true;
            backup(file);
        }
        save(file.toFile(), server.registryAccess());
    }

    private static void backup(Path file) {
        if (!Files.exists(file)) {
            return;
        }
        try {
            Files.copy(file, file.resolveSibling(NAME + ".dat_old"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.warn("[timevault] could not write backup of {}", file, e);
        }
    }

    private static Path dataFile(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(NAME + ".dat");
    }

    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MinecraftServer server = player.getServer();
            if (server != null) {
                get(server).flush(server);
            }
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        get(event.getServer()).flush(event.getServer());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        pools.forEach((teamId, pool) -> {
            if (pool.isEmpty()) {
                return;
            }
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Team", teamId);
            entry.put("Pool", pool.save(provider));
            list.add(entry);
        });
        tag.put("Pools", list);
        return tag;
    }

    private static TimeVaultStorage load(CompoundTag tag, HolderLookup.Provider provider) {
        TimeVaultStorage storage = new TimeVaultStorage(false);
        ListTag list = tag.getList("Pools", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            storage.pools.put(entry.getUUID("Team"), TimeVaultPool.load(entry.getCompound("Pool"), provider));
        }
        return storage;
    }
}
