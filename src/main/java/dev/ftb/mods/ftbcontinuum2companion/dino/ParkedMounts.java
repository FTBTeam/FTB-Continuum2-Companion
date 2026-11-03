package dev.ftb.mods.ftbcontinuum2companion.dino;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public final class ParkedMounts extends SavedData {
    public static final String NAME = "continuum2_parked_mounts";

    private static final SavedData.Factory<ParkedMounts> FACTORY =
            new SavedData.Factory<>(ParkedMounts::new, ParkedMounts::load, null);

    public record Parked(UUID mount, UUID owner, ResourceKey<Level> dimension, ChunkPos chunk) {}

    private final Map<UUID, Parked> byMount = new HashMap<>();

    private ParkedMounts() {}

    public static ParkedMounts get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public void park(Parked parked) {
        if (!parked.equals(byMount.put(parked.mount(), parked))) {
            setDirty();
        }
    }

    public void forget(UUID mount) {
        if (byMount.remove(mount) != null) {
            setDirty();
        }
    }

    public List<Parked> ownedBy(UUID owner, ResourceKey<Level> dimension) {
        return byMount.values().stream()
                .filter(parked ->
                        parked.owner().equals(owner) && parked.dimension().equals(dimension))
                .toList();
    }

    private static ParkedMounts load(CompoundTag tag, HolderLookup.Provider registries) {
        ParkedMounts mounts = new ParkedMounts();
        ListTag list = tag.getList("Mounts", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ResourceLocation dimension = ResourceLocation.tryParse(entry.getString("Dimension"));
            if (!entry.hasUUID("Mount") || !entry.hasUUID("Owner") || dimension == null) {
                continue;
            }
            Parked parked = new Parked(
                    entry.getUUID("Mount"),
                    entry.getUUID("Owner"),
                    ResourceKey.create(Registries.DIMENSION, dimension),
                    new ChunkPos(entry.getLong("Chunk")));
            mounts.byMount.put(parked.mount(), parked);
        }
        return mounts;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        byMount.values().forEach(parked -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Mount", parked.mount());
            entry.putUUID("Owner", parked.owner());
            entry.putString("Dimension", parked.dimension().location().toString());
            entry.putLong("Chunk", parked.chunk().toLong());
            list.add(entry);
        });
        tag.put("Mounts", list);
        return tag;
    }
}
