package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class LostCityTrackLinks extends SavedData {
    public static final String NAME = "continuum2_lost_city_track_links";

    private static final SavedData.Factory<LostCityTrackLinks> FACTORY =
            new SavedData.Factory<>(LostCityTrackLinks::new, LostCityTrackLinks::load, null);

    private final LongSet pending = new LongOpenHashSet();
    private final LongSet written = new LongOpenHashSet();
    private final LongSet trains = new LongOpenHashSet();

    private LostCityTrackLinks() {}

    public static LostCityTrackLinks get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public void addPending(long chunk) {
        if (pending.add(chunk)) {
            setDirty();
        }
    }

    public boolean takePending(long chunk) {
        if (pending.remove(chunk)) {
            setDirty();
            return true;
        }
        return false;
    }

    public boolean isPending(long chunk) {
        return pending.contains(chunk);
    }

    public int pendingCount() {
        return pending.size();
    }

    public boolean isWritten(long site) {
        return written.contains(site);
    }

    public void markWritten(long site) {
        if (written.add(site)) {
            setDirty();
        }
    }

    public boolean trainChecked(long chunk) {
        return trains.contains(chunk);
    }

    public void markTrainChecked(long chunk) {
        if (trains.add(chunk)) {
            setDirty();
        }
    }

    public int writtenCount() {
        return written.size();
    }

    private static LostCityTrackLinks load(CompoundTag tag, HolderLookup.Provider registries) {
        LostCityTrackLinks links = new LostCityTrackLinks();
        for (long chunk : tag.getLongArray("Pending")) {
            links.pending.add(chunk);
        }
        for (long site : tag.getLongArray("Written")) {
            links.written.add(site);
        }
        for (long chunk : tag.getLongArray("Trains")) {
            links.trains.add(chunk);
        }
        return links;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("Pending", pending.toLongArray());
        tag.putLongArray("Written", written.toLongArray());
        tag.putLongArray("Trains", trains.toLongArray());
        return tag;
    }
}
