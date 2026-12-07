package dev.ftb.mods.ftbcontinuum2companion.compat.nautec;

import com.breakinblocks.nautec.content.resonance.NetworkBattery;
import com.breakinblocks.nautec.content.resonance.ResonanceNodeBlockEntity;
import com.breakinblocks.nautec.content.resonance.SatelliteArrayBlockEntity;
import com.breakinblocks.nautec.content.resonance.SatelliteGrid;
import com.breakinblocks.nautec.content.resonantstorage.ResonantStorage;
import com.breakinblocks.nautec.utils.SavedDataType;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.CrossEraFluids;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class NautecEraZones {
    private static final String WIRELESS_SHARED = "*";
    private static final Map<String, SavedDataType<ResonantStorage>> STORAGE_TYPES = new ConcurrentHashMap<>();

    private NautecEraZones() {}

    public record Zone(
            List<SatelliteArrayBlockEntity> arrays,
            List<ResonanceNodeBlockEntity> nodes,
            List<NetworkBattery> batteries,
            List<ServerPlayer> players) {}

    public static boolean active() {
        return CompanionConfig.nautecEraGate() && !TimeVaultEras.all().isEmpty();
    }

    public static Collection<Zone> energyZones(
            List<SatelliteArrayBlockEntity> arrays,
            List<ResonanceNodeBlockEntity> nodes,
            List<NetworkBattery> batteries,
            List<ServerPlayer> players) {
        Map<String, Zone> zones = new LinkedHashMap<>();
        for (SatelliteArrayBlockEntity array : arrays) {
            zone(zones, array.getLevel()).arrays().add(array);
        }
        for (ResonanceNodeBlockEntity node : nodes) {
            zone(zones, node.getLevel()).nodes().add(node);
        }
        for (NetworkBattery battery : batteries) {
            zone(zones, battery.getLevel()).batteries().add(battery);
        }
        for (ServerPlayer player : players) {
            zone(zones, player.level()).players().add(player);
        }
        return zones.values();
    }

    public static SatelliteGrid.Link linkInZone(@Nullable Level level, UUID network, SatelliteGrid.Link whole) {
        if (!active() || level == null) {
            return whole;
        }
        String zone = energyZone(level);
        boolean split = false;
        List<SatelliteArrayBlockEntity> arrays = new ArrayList<>();
        for (SatelliteArrayBlockEntity array : SatelliteGrid.members(network)) {
            if (zone.equals(energyZone(array.getLevel()))) {
                arrays.add(array);
            } else {
                split = true;
            }
        }
        List<ResonanceNodeBlockEntity> nodes = new ArrayList<>();
        for (ResonanceNodeBlockEntity node : SatelliteGrid.nodes(network)) {
            if (zone.equals(energyZone(node.getLevel()))) {
                nodes.add(node);
            } else {
                split = true;
            }
        }
        return split ? SatelliteGrid.compute(arrays, nodes) : whole;
    }

    public static boolean sharesFluidsAcrossEras(@Nullable Level level) {
        return active() && CrossEraFluids.sharedEra(level);
    }

    public static ResonantStorage resonantStorage(MinecraftServer server, @Nullable Level level, boolean cistern) {
        String zone = cistern && sharesFluidsAcrossEras(level)
                ? CrossEraFluids.SHARED_ZONE
                : EraChecks.eraOrUnanchored(level);
        SavedDataType<ResonantStorage> type = STORAGE_TYPES.computeIfAbsent(
                zone,
                era -> new SavedDataType<>(
                        ResourceLocation.fromNamespaceAndPath("continuum2", "nautec_resonant_storage_" + era),
                        ResonantStorage::new,
                        ResonantStorage.CODEC));
        return type.get(server.overworld().getDataStorage());
    }

    private static Zone zone(Map<String, Zone> zones, @Nullable Level level) {
        return zones.computeIfAbsent(
                energyZone(level),
                key -> new Zone(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>()));
    }

    private static String energyZone(@Nullable Level level) {
        return EraChecks.wirelessEnergyEraAllowed(level) ? WIRELESS_SHARED : EraChecks.eraOrUnanchored(level);
    }
}
