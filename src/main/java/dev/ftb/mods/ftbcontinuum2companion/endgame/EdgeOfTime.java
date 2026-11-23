package dev.ftb.mods.ftbcontinuum2companion.endgame;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

public final class EdgeOfTime {
    public static final ResourceKey<Level> LEVEL =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("ftb", "edge_of_time"));
    public static final ResourceKey<DimensionType> TARDIS_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, ResourceLocation.fromNamespaceAndPath("dwm", "tardis"));

    private EdgeOfTime() {}

    static void init() {
        NeoForge.EVENT_BUS.addListener(EdgeOfTime::onJoin);
    }

    public static boolean isTardisInterior(Level level) {
        return level.dimensionTypeRegistration().is(TARDIS_TYPE);
    }

    public static boolean isAttuned(MinecraftServer server, ResourceKey<Level> tardis) {
        return server != null && Attunements.get(server).tardises.contains(tardis.location());
    }

    static boolean attune(MinecraftServer server, ResourceKey<Level> tardis) {
        Attunements attunements = Attunements.get(server);
        if (!attunements.tardises.add(tardis.location())) {
            return false;
        }
        attunements.setDirty();
        return true;
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide()
                && event.getEntity() instanceof Enemy
                && event.getLevel().dimension().equals(LEVEL)) {
            event.setCanceled(true);
        }
    }

    private static final class Attunements extends SavedData {
        private static final String NAME = "continuum2_edge_of_time";
        private static final SavedData.Factory<Attunements> FACTORY =
                new SavedData.Factory<>(Attunements::new, Attunements::load, null);

        private final Set<ResourceLocation> tardises = new LinkedHashSet<>();

        private static Attunements get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
        }

        private static Attunements load(CompoundTag tag, HolderLookup.Provider registries) {
            Attunements attunements = new Attunements();
            ListTag list = tag.getList("Tardises", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                ResourceLocation id = ResourceLocation.tryParse(list.getString(i));
                if (id != null) {
                    attunements.tardises.add(id);
                }
            }
            return attunements;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            tardises.forEach(id -> list.add(StringTag.valueOf(id.toString())));
            tag.put("Tardises", list);
            return tag;
        }
    }
}
