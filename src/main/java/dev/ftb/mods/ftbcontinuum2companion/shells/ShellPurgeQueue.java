package dev.ftb.mods.ftbcontinuum2companion.shells;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public final class ShellPurgeQueue extends SavedData {
    public static final String NAME = "continuum2_shell_purges";

    private static final SavedData.Factory<ShellPurgeQueue> FACTORY =
            new SavedData.Factory<>(ShellPurgeQueue::new, ShellPurgeQueue::load, null);

    private final Set<UUID> pending = new LinkedHashSet<>();

    private ShellPurgeQueue() {}

    public static ShellPurgeQueue get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public void enqueue(UUID playerId) {
        if (pending.add(playerId)) {
            setDirty();
        }
    }

    public boolean take(UUID playerId) {
        if (!pending.remove(playerId)) {
            return false;
        }
        setDirty();
        return true;
    }

    public boolean contains(UUID playerId) {
        return pending.contains(playerId);
    }

    public boolean isEmpty() {
        return pending.isEmpty();
    }

    private static ShellPurgeQueue load(CompoundTag tag, HolderLookup.Provider registries) {
        ShellPurgeQueue queue = new ShellPurgeQueue();
        ListTag entries = tag.getList("Pending", Tag.TAG_INT_ARRAY);
        for (int i = 0; i < entries.size(); i++) {
            queue.pending.add(NbtUtils.loadUUID(entries.get(i)));
        }
        return queue;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        pending.forEach(playerId -> entries.add(NbtUtils.createUUID(playerId)));
        tag.put("Pending", entries);
        return tag;
    }
}
