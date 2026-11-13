package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import java.io.BufferedWriter;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.setup.Registration;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import mcjty.lostcities.worldgen.street.HierarchicalStreetPlanner;
import mcjty.lostcities.worldgen.street.PlannedRoadType;
import mcjty.lostcities.worldgen.street.PlannedStreetInfo;
import mcjty.lostcities.worldgen.street.RoadDirection;
import net.minecraft.server.level.ServerLevel;

public final class LostCityRoadStubs {
    private static final int MIN_RUN = 4;

    private LostCityRoadStubs() {}

    public static PlannedRoadType resolve(
            PlannedRoadType type,
            ChunkCoord coord,
            IDimensionInfo dim,
            LostCityProfile profile,
            PlannedStreetInfo info) {
        if (type == PlannedRoadType.NONE || type == PlannedRoadType.PRIMARY || info == null) {
            return type;
        }
        HierarchicalStreetPlanner planner = dim.getStreetPlanner();
        if (planner == null) {
            return type;
        }
        Set<ChunkCoord> seen = new HashSet<>();
        ArrayDeque<ChunkCoord> todo = new ArrayDeque<>();
        seen.add(coord);
        todo.add(coord);
        while (!todo.isEmpty()) {
            ChunkCoord here = todo.poll();
            PlannedStreetInfo street = here.equals(coord) ? info : planner.getStreetInfo(here.chunkX(), here.chunkZ());
            for (RoadDirection dir : RoadDirection.values()) {
                if (!street.connects(dir)) {
                    continue;
                }
                ChunkCoord next = here.offset(dir.stepX(), dir.stepZ());
                if (seen.contains(next)
                        || BuildingInfo.getProfile(next, dim) != profile
                        || !BuildingInfo.isCityRaw(next, dim, profile)) {
                    continue;
                }
                PlannedStreetInfo nextStreet = planner.getStreetInfo(next.chunkX(), next.chunkZ());
                if (!nextStreet.isRoad() || !nextStreet.connects(opposite(dir))) {
                    continue;
                }
                if (nextStreet.roadType() == PlannedRoadType.PRIMARY) {
                    return type;
                }
                seen.add(next);
                if (seen.size() >= MIN_RUN) {
                    return type;
                }
                todo.add(next);
            }
        }
        return PlannedRoadType.NONE;
    }

    private static RoadDirection opposite(RoadDirection dir) {
        for (RoadDirection other : RoadDirection.values()) {
            if (other.stepX() == -dir.stepX() && other.stepZ() == -dir.stepZ()) {
                return other;
            }
        }
        return dir;
    }

    public static int writeStreets(ServerLevel level, int cx, int cz, int radius, BufferedWriter out)
            throws IOException {
        IDimensionInfo dim = Registration.LOSTCITY_FEATURE.get().getDimensionInfo(level);
        out.write("chunk_x\tchunk_z\tcity\tbuilding\traw\tplanned\n");
        if (dim == null) {
            return 0;
        }
        int lines = 0;
        for (int z = cz - radius; z <= cz + radius; z++) {
            for (int x = cx - radius; x <= cx + radius; x++) {
                BuildingInfo info = BuildingInfo.getBuildingInfo(new ChunkCoord(dim.getType(), x, z), dim);
                out.write(x + "\t" + z + "\t" + info.isCity + "\t" + info.hasBuilding + "\t" + info.rawPlannedRoadType
                        + "\t" + info.plannedRoadType + "\n");
                lines++;
            }
        }
        return lines;
    }
}
