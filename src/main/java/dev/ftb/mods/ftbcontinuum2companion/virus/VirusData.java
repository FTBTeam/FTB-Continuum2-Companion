package dev.ftb.mods.ftbcontinuum2companion.virus;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

final class VirusData extends SavedData {
    private static final String NAME = "continuum2_virus";
    private static final SavedData.Factory<VirusData> FACTORY =
            new SavedData.Factory<>(VirusData::new, VirusData::load, null);

    final Map<Long, Long> infected = new HashMap<>();
    final Map<Long, Long> nextSpread = new HashMap<>();
    final Map<Long, Long> immune = new HashMap<>();
    final Map<UUID, Long> lastOutbreak = new HashMap<>();

    static VirusData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    private static VirusData load(CompoundTag tag, HolderLookup.Provider registries) {
        VirusData data = new VirusData();
        read(tag.getList("Infected", Tag.TAG_COMPOUND), data.infected);
        read(tag.getList("NextSpread", Tag.TAG_COMPOUND), data.nextSpread);
        read(tag.getList("Immune", Tag.TAG_COMPOUND), data.immune);
        for (Tag t : tag.getList("LastOutbreak", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            data.lastOutbreak.put(c.getUUID("Team"), c.getLong("PlaySeconds"));
        }
        return data;
    }

    private static void read(ListTag list, Map<Long, Long> into) {
        for (Tag t : list) {
            CompoundTag c = (CompoundTag) t;
            into.put(c.getLong("Pos"), c.getLong("Until"));
        }
    }

    private static ListTag write(Map<Long, Long> from) {
        ListTag list = new ListTag();
        from.forEach((pos, until) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("Pos", pos);
            c.putLong("Until", until);
            list.add(c);
        });
        return list;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("Infected", write(infected));
        tag.put("NextSpread", write(nextSpread));
        tag.put("Immune", write(immune));
        ListTag outbreaks = new ListTag();
        lastOutbreak.forEach((team, seconds) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("Team", team);
            c.putLong("PlaySeconds", seconds);
            outbreaks.add(c);
        });
        tag.put("LastOutbreak", outbreaks);
        return tag;
    }
}
