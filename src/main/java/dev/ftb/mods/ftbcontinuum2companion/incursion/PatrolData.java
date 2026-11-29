package dev.ftb.mods.ftbcontinuum2companion.incursion;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

final class PatrolData extends SavedData {
    private static final String NAME = "continuum2_temporal_patrol";
    private static final SavedData.Factory<PatrolData> FACTORY =
            new SavedData.Factory<>(PatrolData::new, PatrolData::load, null);

    private final Map<UUID, Long> onlineSeconds = new HashMap<>();
    private final Map<UUID, Long> lastEnd = new HashMap<>();

    static PatrolData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    void tickTeam(UUID team) {
        onlineSeconds.merge(team, 1L, Long::sum);
        setDirty();
    }

    long playSeconds(UUID team) {
        return onlineSeconds.getOrDefault(team, 0L);
    }

    boolean cooledDown(UUID team, long cooldownSeconds) {
        Long end = lastEnd.get(team);
        return end == null || playSeconds(team) - end >= cooldownSeconds;
    }

    void markEnded(UUID team) {
        lastEnd.put(team, playSeconds(team));
        setDirty();
    }

    void clearCooldown(UUID team) {
        lastEnd.remove(team);
        setDirty();
    }

    private static PatrolData load(CompoundTag tag, HolderLookup.Provider registries) {
        PatrolData data = new PatrolData();
        CompoundTag online = tag.getCompound("online");
        for (String key : online.getAllKeys()) {
            data.onlineSeconds.put(UUID.fromString(key), online.getLong(key));
        }
        CompoundTag ends = tag.getCompound("last_end");
        for (String key : ends.getAllKeys()) {
            data.lastEnd.put(UUID.fromString(key), ends.getLong(key));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag online = new CompoundTag();
        onlineSeconds.forEach((team, seconds) -> online.putLong(team.toString(), seconds));
        tag.put("online", online);
        CompoundTag ends = new CompoundTag();
        lastEnd.forEach((team, seconds) -> ends.putLong(team.toString(), seconds));
        tag.put("last_end", ends);
        return tag;
    }
}
