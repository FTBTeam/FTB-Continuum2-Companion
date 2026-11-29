package dev.ftb.mods.ftbcontinuum2companion.incursion;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import org.slf4j.Logger;

public final class PatrolRosters extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new Gson();
    private static final String NAMESPACE = "ftb";

    private static Map<String, Roster> rosters = Map.of();

    public PatrolRosters() {
        super(GSON, "temporal_patrol/roster");
    }

    public static Optional<Roster> forEra(String era) {
        return Optional.ofNullable(rosters.get(era));
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Roster> loaded = new HashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> file : files.entrySet()) {
            if (!NAMESPACE.equals(file.getKey().getNamespace())) {
                continue;
            }
            try {
                Roster roster = parse(file.getKey(), file.getValue().getAsJsonObject());
                loaded.put(roster.era(), roster);
            } catch (RuntimeException e) {
                LOGGER.error("Temporal Patrol roster {} could not be read, that era gets no patrols", file.getKey(), e);
            }
        }
        rosters = Map.copyOf(loaded);
        LOGGER.info("Loaded {} Temporal Patrol roster(s): {}", rosters.size(), rosters.keySet());
    }

    private static Roster parse(ResourceLocation file, JsonObject json) {
        String era = GsonHelper.getAsString(json, "era");
        JsonObject size = GsonHelper.getAsJsonObject(json, "size");
        int min = GsonHelper.getAsInt(size, "min");
        int max = Math.max(min, GsonHelper.getAsInt(size, "max"));
        List<Entry> mobs = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(json, "mobs")) {
            JsonObject mob = element.getAsJsonObject();
            ResourceLocation id = ResourceLocation.parse(GsonHelper.getAsString(mob, "entity"));
            Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
            if (type.isEmpty()) {
                LOGGER.warn("Temporal Patrol roster {} names {}, which is not registered; skipping it", file, id);
                continue;
            }
            String advancement = GsonHelper.getAsString(mob, "advancement", "");
            mobs.add(new Entry(
                    type.get(),
                    Math.max(1, GsonHelper.getAsInt(mob, "weight", 1)),
                    Math.max(1, GsonHelper.getAsInt(mob, "max_per_patrol", 64)),
                    advancement.isEmpty() ? null : ResourceLocation.parse(advancement)));
        }
        return new Roster(era, min, max, List.copyOf(mobs));
    }

    public record Entry(EntityType<?> type, int weight, int maxPerPatrol, ResourceLocation advancement) {}

    public record Roster(String era, int min, int max, List<Entry> mobs) {
        public List<EntityType<?>> pick(RandomSource random, java.util.function.Predicate<Entry> allowed) {
            List<Entry> pool = new ArrayList<>(mobs.stream().filter(allowed).toList());
            List<EntityType<?>> picked = new ArrayList<>();
            if (pool.isEmpty()) {
                return picked;
            }
            Map<EntityType<?>, Integer> counts = new HashMap<>();
            int size = min + random.nextInt(max - min + 1);
            for (int i = 0; i < size && !pool.isEmpty(); i++) {
                int total = pool.stream().mapToInt(Entry::weight).sum();
                int roll = random.nextInt(total);
                Entry chosen = pool.getFirst();
                for (Entry entry : pool) {
                    roll -= entry.weight();
                    if (roll < 0) {
                        chosen = entry;
                        break;
                    }
                }
                picked.add(chosen.type());
                int count = counts.merge(chosen.type(), 1, Integer::sum);
                if (count >= chosen.maxPerPatrol()) {
                    pool.remove(chosen);
                }
            }
            return picked;
        }
    }
}
