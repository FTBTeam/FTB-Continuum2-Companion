package dev.ftb.mods.ftbcontinuum2companion.verifier;

import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntPredicate;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class WorldConditions {
    private static final Logger LOGGER = LoggerFactory.getLogger(WorldConditions.class);

    private WorldConditions() {}

    static Map<Node, Integer> resolve(MinecraftServer server, Map<Node, MachineConditions.WorldNeed> needs) {
        Map<Node, Integer> orders = new HashMap<>();
        if (needs.isEmpty()) {
            return orders;
        }
        for (ServerLevel level : server.getAllLevels()) {
            Optional<Era> era = TimeVaultEras.eraFor(level);
            if (era.isEmpty()) {
                continue;
            }
            int order = era.get().order();
            Set<Holder<Biome>> biomes = null;
            for (Map.Entry<Node, MachineConditions.WorldNeed> entry : needs.entrySet()) {
                MachineConditions.WorldNeed need = entry.getValue();
                boolean met;
                if (need.excluded().contains(level.dimension())) {
                    met = false;
                } else if (need.dimension() != null) {
                    met = need.dimension().equals(level.dimension());
                } else if (need.biome() != null) {
                    if (biomes == null) {
                        biomes = possibleBiomes(level);
                    }
                    met = biomes.stream().anyMatch(holder -> need.biome().map(holder::is, holder::is));
                } else {
                    met = false;
                }
                if (met) {
                    orders.merge(entry.getKey(), order, Math::min);
                }
            }
        }
        List<String> never = new ArrayList<>();
        for (Map.Entry<Node, MachineConditions.WorldNeed> entry : needs.entrySet()) {
            if (!orders.containsKey(entry.getKey())) {
                never.add(entry.getValue().label());
            }
        }
        if (!never.isEmpty()) {
            never.sort(null);
            LOGGER.warn(
                    "[verifier] {} world condition(s) on MI recipes match no loaded dimension that belongs to an era,"
                            + " so recipes needing them never run:",
                    never.size());
            for (String label : never) {
                LOGGER.warn("[verifier]   {}", label);
            }
        }
        return orders;
    }

    static Set<Node> availableIn(Map<Node, Integer> orders, String era) {
        Optional<Era> target = TimeVaultEras.byId(era);
        if (target.isEmpty()) {
            return Set.of();
        }
        int order = target.get().order();
        return availableIn(orders, candidate -> candidate <= order);
    }

    static Set<Node> availableIn(Map<Node, Integer> orders, IntPredicate scope) {
        if (orders.isEmpty()) {
            return Set.of();
        }
        Set<Node> out = new LinkedHashSet<>();
        for (Map.Entry<Node, Integer> entry : orders.entrySet()) {
            if (scope.test(entry.getValue())) {
                out.add(entry.getKey());
            }
        }
        return out;
    }

    private static Set<Holder<Biome>> possibleBiomes(ServerLevel level) {
        try {
            return level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
        } catch (RuntimeException e) {
            return Set.of();
        }
    }
}
