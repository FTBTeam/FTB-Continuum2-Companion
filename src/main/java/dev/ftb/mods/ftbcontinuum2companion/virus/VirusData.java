package dev.ftb.mods.ftbcontinuum2companion.virus;

import java.util.HashMap;
import java.util.Map;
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

    static VirusData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    private static VirusData load(CompoundTag tag, HolderLookup.Provider registries) {
        VirusData data = new VirusData();
        read(tag.getList("Infected", Tag.TAG_COMPOUND), data.infected);
        read(tag.getList("NextSpread", Tag.TAG_COMPOUND), data.nextSpread);
        read(tag.getList("Immune", Tag.TAG_COMPOUND), data.immune);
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
        return tag;
    }
}
