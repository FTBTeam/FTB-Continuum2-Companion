package dev.ftb.mods.ftbcontinuum2companion.shells;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public final class ShellPurgeQueue extends SavedData {
    public static final String NAME = "continuum2_shell_purges";

    private static final SavedData.Factory<ShellPurgeQueue> FACTORY =
        new SavedData.Factory<>(ShellPurgeQueue::new, ShellPurgeQueue::load, null);

    private final Map<UUID, Set<ResourceLocation>> pending = new HashMap<>();

    private ShellPurgeQueue() {
    }

    public static ShellPurgeQueue get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public void enqueue(UUID playerId, ResourceLocation dimension) {
        if (pending.computeIfAbsent(playerId, key -> new LinkedHashSet<>()).add(dimension)) {
            setDirty();
        }
    }

    public List<ResourceLocation> take(UUID playerId) {
        Set<ResourceLocation> dimensions = pending.remove(playerId);
        if (dimensions == null || dimensions.isEmpty()) {
            return List.of();
        }
        setDirty();
        return List.copyOf(dimensions);
    }

    public boolean isEmpty() {
        return pending.isEmpty();
    }

    private static ShellPurgeQueue load(CompoundTag tag, HolderLookup.Provider registries) {
        ShellPurgeQueue queue = new ShellPurgeQueue();
        ListTag entries = tag.getList("Pending", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            if (!entry.hasUUID("Player")) {
                continue;
            }
            UUID playerId = entry.getUUID("Player");
            ListTag dimensions = entry.getList("Dimensions", Tag.TAG_STRING);
            for (int j = 0; j < dimensions.size(); j++) {
                ResourceLocation dimension = ResourceLocation.tryParse(dimensions.getString(j));
                if (dimension != null) {
                    queue.pending.computeIfAbsent(playerId, key -> new LinkedHashSet<>()).add(dimension);
                }
            }
        }
        return queue;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        List<UUID> playerIds = new ArrayList<>(pending.keySet());
        for (UUID playerId : playerIds) {
            Set<ResourceLocation> dimensions = pending.get(playerId);
            if (dimensions == null || dimensions.isEmpty()) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", playerId);
            ListTag list = new ListTag();
            dimensions.forEach(dimension -> list.add(StringTag.valueOf(dimension.toString())));
            entry.put("Dimensions", list);
            entries.add(entry);
        }
        tag.put("Pending", entries);
        return tag;
    }
}
