package dev.ftb.mods.ftbcontinuum2companion.timevault.data;

import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.event.TeamEvent;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TimeVaultTeams {
    private static final Logger LOGGER = LoggerFactory.getLogger(TimeVaultTeams.class);

    private TimeVaultTeams() {}

    public static void init() {
        TeamEvent.DELETED.register(event -> onTeamDeleted(event.getTeam()));
    }

    private static void onTeamDeleted(Team team) {
        MinecraftServer server = FTBTeamsAPI.api().isManagerLoaded()
                ? FTBTeamsAPI.api().getManager().getServer()
                : null;
        if (server == null) {
            return;
        }
        TimeVaultStorage storage = TimeVaultStorage.get(server);
        if (storage.peekPools(team.getId()).values().stream().allMatch(TimeVaultPool::isEmpty)) {
            return;
        }
        LOGGER.warn(
                "[timevault] team {} ({}) was deleted with a non-empty pool; the pool is orphaned, not destroyed. "
                        + "Recover it with /continuum2 timevault dump {} <player>",
                team.getId(),
                team.getShortName(),
                team.getId());
    }

    public static List<UUID> orphanedPools(MinecraftServer server) {
        if (!FTBTeamsAPI.api().isManagerLoaded()) {
            return List.of();
        }
        Set<UUID> live = FTBTeamsAPI.api().getManager().getTeams().stream()
                .map(Team::getId)
                .collect(Collectors.toSet());
        TimeVaultStorage storage = TimeVaultStorage.get(server);
        return storage.teams().stream()
                .filter(teamId -> !live.contains(teamId))
                .filter(teamId -> storage.peekPools(teamId).values().stream().anyMatch(pool -> !pool.isEmpty()))
                .sorted()
                .toList();
    }
}
