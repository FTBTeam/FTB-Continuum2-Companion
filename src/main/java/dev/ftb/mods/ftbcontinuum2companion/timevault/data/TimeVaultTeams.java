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

/**
 * Team lifecycle policy: pools are never copied, merged or migrated.
 *
 * Because a pool is keyed purely by team UUID, every churn case already behaves correctly with
 * no work at all — forming a party gives that party a fresh empty pool and leaves the personal
 * pool dormant, leaving the party makes the personal pool live again untouched, and disbanding
 * simply leaves the party's pool with no live team pointing at it.
 *
 * Deliberately there is no "distribute contents on disband" handler. Both PLAYER_LEFT_PARTY
 * (with getTeamDeleted() set) and DELETED fire for a disband, so any redistribution would run
 * twice and duplicate the pool. Orphaned pools are kept intact and recovered by an operator
 * through /continuum2 timevault orphans and /continuum2 timevault dump.
 */
public final class TimeVaultTeams {
    private static final Logger LOGGER = LoggerFactory.getLogger(TimeVaultTeams.class);

    private TimeVaultTeams() {
    }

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
        TimeVaultPool pool = storage.peekPool(team.getId());
        if (pool == null || pool.isEmpty()) {
            return;
        }
        LOGGER.warn("[timevault] team {} ({}) was deleted with a non-empty pool; the pool is orphaned, not destroyed. "
            + "Recover it with /continuum2 timevault dump {} <player>", team.getId(), team.getShortName(), team.getId());
        storage.markChangedAndFlush(server);
    }

    /** Pool keys with no live team behind them. */
    public static List<UUID> orphanedPools(MinecraftServer server) {
        if (!FTBTeamsAPI.api().isManagerLoaded()) {
            return List.of();
        }
        Set<UUID> live = FTBTeamsAPI.api().getManager().getTeams().stream()
            .map(Team::getId)
            .collect(Collectors.toSet());
        return TimeVaultStorage.get(server).pools().entrySet().stream()
            .filter(entry -> !live.contains(entry.getKey()))
            .filter(entry -> !entry.getValue().isEmpty())
            .map(java.util.Map.Entry::getKey)
            .sorted()
            .toList();
    }
}
