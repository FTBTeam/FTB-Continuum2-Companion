package dev.ftb.mods.ftbcontinuum2companion.drone;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import dev.ftb.mods.ftbcontinuum2companion.drone.corrupted.CorruptedMobs;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.slf4j.Logger;

public final class DroneEvents {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceKey<Level> MODERN =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("ftb", "modern"));
    private static final int PLAYER_RANGE = 128;
    private static final int NATURAL_RANGE = 64;

    private static Map<ResourceLocation, List<Entry>> rosters = Map.of();

    private DroneEvents() {}

    record Group(EntityType<?> type, int min, int max) {}

    record Entry(String id, int weight, List<Group> groups, ResourceLocation advancement) {}

    static void init() {
        NeoForge.EVENT_BUS.addListener(DroneEvents::onReload);
    }

    private static void onReload(AddReloadListenerEvent event) {
        event.addListener(new Loader());
    }

    public static boolean enabled() {
        return DroneConfig.EVENTS_ENABLED.get();
    }

    public static boolean allowedIn(ServerPlayer player) {
        return rosters.containsKey(player.level().dimension().location());
    }

    public static int cooldownMinutes() {
        return DroneConfig.EVENT_COOLDOWN_MINUTES.get();
    }

    public static List<String> entryIds(ServerPlayer player) {
        return rosters.getOrDefault(player.level().dimension().location(), List.of()).stream()
                .map(Entry::id)
                .toList();
    }

    private static boolean needsHosts(Entry entry) {
        return entry.groups().stream().anyMatch(group -> group.type() == DroneContent.PARASITE.get());
    }

    private static boolean hostsNear(ServerPlayer player) {
        return !player.serverLevel()
                .getEntitiesOfClass(
                        Mob.class,
                        player.getBoundingBox().inflate(DroneConfig.PARASITE_SEARCH_RANGE.get()),
                        m -> m.isAlive()
                                && m.getType().is(ParasiteEntity.INFECTABLE)
                                && !ParasiteEntity.isPet(m)
                                && CorruptedMobs.canTurn(m))
                .isEmpty();
    }

    public static int hostileNear(ServerPlayer player) {
        return player.serverLevel()
                .getEntitiesOfClass(
                        AbstractDrone.class,
                        player.getBoundingBox().inflate(PLAYER_RANGE),
                        d -> d.isAlive() && !d.isHacked())
                .size();
    }

    public static boolean start(
            MinecraftServer server,
            ServerPlayer player,
            UUID team,
            Predicate<ResourceLocation> hasAdvancement,
            Predicate<BlockPos> blocked) {
        return start(server, player, team, hasAdvancement, blocked, null);
    }

    public static boolean start(
            MinecraftServer server,
            ServerPlayer player,
            UUID team,
            Predicate<ResourceLocation> hasAdvancement,
            Predicate<BlockPos> blocked,
            String forcedEntry) {
        List<Entry> roster = rosters.get(player.level().dimension().location());
        if (roster == null) {
            return false;
        }
        boolean forced = forcedEntry != null;
        int room = forced ? Integer.MAX_VALUE : DroneConfig.MAX_HOSTILE_PER_PLAYER.get() - hostileNear(player);
        if (room <= 0) {
            return false;
        }
        String last = Data.get(server).last(team);
        List<Entry> allowed = new ArrayList<>();
        int total = 0;
        Boolean hosts = null;
        for (Entry entry : roster) {
            if (!(forced && !forcedEntry.isEmpty()) && needsHosts(entry)) {
                if (hosts == null) {
                    hosts = hostsNear(player);
                }
                if (!hosts) {
                    continue;
                }
            }
            if (forced) {
                if (!forcedEntry.isEmpty() && !entry.id().equals(forcedEntry)) {
                    continue;
                }
            } else if (entry.advancement() != null && !hasAdvancement.test(entry.advancement())) {
                continue;
            } else if (roster.size() > 1 && entry.id().equals(last)) {
                continue;
            }
            allowed.add(entry);
            total += entry.weight();
        }
        if (allowed.isEmpty() || total <= 0) {
            return false;
        }
        RandomSource random = player.getRandom();
        int roll = random.nextInt(total);
        Entry picked = allowed.get(0);
        for (Entry entry : allowed) {
            roll -= entry.weight();
            if (roll < 0) {
                picked = entry;
                break;
            }
        }
        int spawned = 0;
        for (Group group : picked.groups()) {
            int count = Mth.nextInt(random, group.min(), group.max());
            for (int i = 0; i < count && spawned < room; i++) {
                if (spawnNear(player, group.type(), 16, 24, blocked)) {
                    spawned++;
                }
            }
        }
        if (spawned == 0) {
            return false;
        }
        Data.get(server).setLast(team, picked.id());
        player.sendSystemMessage(
                Component.translatable("message.continuum2.drone_event").withStyle(ChatFormatting.DARK_RED));
        LOGGER.info("Drone event {} started for {} ({} drones)", picked.id(), player.getScoreboardName(), spawned);
        return true;
    }

    public static void naturalSpawn(ServerPlayer player, Predicate<BlockPos> blocked) {
        if (player.level().dimension() != MODERN
                || player.getRandom().nextDouble() >= DroneConfig.NATURAL_SPAWN_CHANCE.get()
                || hostileNear(player) >= DroneConfig.MAX_HOSTILE_PER_PLAYER.get()) {
            return;
        }
        EntityType<?>[] types = {DroneContent.SENTINEL.get(), DroneContent.SABOTEUR.get(), DroneContent.PARASITE.get()};
        spawnNear(player, types[player.getRandom().nextInt(types.length)], 24, NATURAL_RANGE, blocked);
    }

    private static boolean spawnNear(
            ServerPlayer player, EntityType<?> type, int minDist, int maxDist, Predicate<BlockPos> blocked) {
        ServerLevel level = player.serverLevel();
        RandomSource random = player.getRandom();
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double dist = minDist + random.nextDouble() * (maxDist - minDist);
            int x = Mth.floor(player.getX() + Math.cos(angle) * dist);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * dist);
            for (int dy = 8; dy >= -4; dy--) {
                BlockPos pos = BlockPos.containing(x, player.getY() + dy, z);
                if (!level.isLoaded(pos)
                        || !level.isEmptyBlock(pos)
                        || !level.isEmptyBlock(pos.above())
                        || level.isEmptyBlock(pos.below(3))) {
                    continue;
                }
                if (blocked.test(pos)) {
                    break;
                }
                if (!(type.create(level) instanceof AbstractDrone drone)) {
                    return false;
                }
                drone.moveTo(pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, random.nextFloat() * 360F, 0F);
                drone.setHome(pos);
                drone.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
                level.addFreshEntity(drone);
                return true;
            }
        }
        return false;
    }

    private static final class Loader extends SimpleJsonResourceReloadListener {
        Loader() {
            super(new com.google.gson.Gson(), "drone_events");
        }

        @Override
        protected void apply(
                Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
            Map<ResourceLocation, List<Entry>> out = new HashMap<>();
            files.forEach((file, json) -> {
                try {
                    JsonObject root = GsonHelper.convertToJsonObject(json, "roster");
                    ResourceLocation dim = ResourceLocation.parse(GsonHelper.getAsString(root, "dimension"));
                    List<Entry> entries = new ArrayList<>();
                    for (JsonElement e : GsonHelper.getAsJsonArray(root, "entries")) {
                        JsonObject o = e.getAsJsonObject();
                        List<Group> groups = new ArrayList<>();
                        for (JsonElement g : GsonHelper.getAsJsonArray(o, "drones")) {
                            JsonObject go = g.getAsJsonObject();
                            ResourceLocation id = ResourceLocation.parse(GsonHelper.getAsString(go, "type"));
                            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE
                                    .getOptional(id)
                                    .orElse(null);
                            if (type == null) {
                                LOGGER.warn("Drone event roster {} names unknown entity {}", file, id);
                                continue;
                            }
                            int min = GsonHelper.getAsInt(go, "min", 1);
                            groups.add(new Group(type, min, Math.max(min, GsonHelper.getAsInt(go, "max", min))));
                        }
                        ResourceLocation adv = o.has("advancement")
                                ? ResourceLocation.parse(GsonHelper.getAsString(o, "advancement"))
                                : null;
                        if (!groups.isEmpty()) {
                            entries.add(new Entry(
                                    GsonHelper.getAsString(o, "id"), GsonHelper.getAsInt(o, "weight", 1), groups, adv));
                        }
                    }
                    if (!entries.isEmpty()) {
                        out.put(dim, List.copyOf(entries));
                    }
                } catch (RuntimeException ex) {
                    LOGGER.error("Bad drone event roster {}: {}", file, ex.getMessage());
                }
            });
            rosters = Map.copyOf(out);
            LOGGER.info("Loaded drone event rosters for {} dimensions", rosters.size());
        }
    }

    static final class Data extends SavedData {
        private static final String NAME = "continuum2_drone_events";
        private static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);
        private final Map<UUID, String> last = new HashMap<>();

        static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
        }

        String last(UUID team) {
            return last.getOrDefault(team, "");
        }

        void setLast(UUID team, String id) {
            last.put(team, id);
            setDirty();
        }

        private static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data data = new Data();
            CompoundTag teams = tag.getCompound("Last");
            for (String key : teams.getAllKeys()) {
                data.last.put(UUID.fromString(key), teams.getString(key));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            CompoundTag teams = new CompoundTag();
            last.forEach((k, v) -> teams.putString(k.toString(), v));
            tag.put("Last", teams);
            return tag;
        }
    }
}
