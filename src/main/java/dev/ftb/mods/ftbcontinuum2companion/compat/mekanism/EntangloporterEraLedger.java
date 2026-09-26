package dev.ftb.mods.ftbcontinuum2companion.compat.mekanism;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import mekanism.common.lib.frequency.Frequency;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public final class EntangloporterEraLedger extends SavedData {
    public static final String NAME = "continuum2_entangloporter_eras";

    private static final SavedData.Factory<EntangloporterEraLedger> FACTORY =
        new SavedData.Factory<>(EntangloporterEraLedger::new, EntangloporterEraLedger::load, null);

    private final Map<String, Set<String>> erasByFrequency = new HashMap<>();

    private EntangloporterEraLedger() {
    }

    public static EntangloporterEraLedger get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public void recordEra(Frequency frequency, String era) {
        Set<String> eras = erasByFrequency.computeIfAbsent(key(frequency), k -> new HashSet<>());
        if (eras.add(era)) {
            setDirty();
        }
    }

    public Set<String> erasFor(Frequency frequency) {
        return erasByFrequency.getOrDefault(key(frequency), Collections.emptySet());
    }

    private static String key(Frequency frequency) {
        return frequency.getIdentity().toString();
    }

    private static EntangloporterEraLedger load(CompoundTag tag, HolderLookup.Provider registries) {
        EntangloporterEraLedger ledger = new EntangloporterEraLedger();
        CompoundTag frequencies = tag.getCompound("Frequencies");
        for (String key : frequencies.getAllKeys()) {
            ListTag eras = frequencies.getList(key, Tag.TAG_STRING);
            Set<String> set = new HashSet<>();
            for (int i = 0; i < eras.size(); i++) {
                set.add(eras.getString(i));
            }
            ledger.erasByFrequency.put(key, set);
        }
        return ledger;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag frequencies = new CompoundTag();
        erasByFrequency.forEach((key, eras) -> {
            ListTag list = new ListTag();
            eras.forEach(era -> list.add(StringTag.valueOf(era)));
            frequencies.put(key, list);
        });
        tag.put("Frequencies", frequencies);
        return tag;
    }
}
