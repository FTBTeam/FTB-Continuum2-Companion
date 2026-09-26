package dev.ftb.mods.ftbcontinuum2companion.timevault.data;

import java.util.Optional;
import java.util.UUID;

import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;

import net.minecraft.server.level.ServerPlayer;

public final class TeamLookup {
    private TeamLookup() {
    }

    public static Optional<Team> teamFor(ServerPlayer player) {
        if (!FTBTeamsAPI.api().isManagerLoaded()) {
            return Optional.empty();
        }
        return FTBTeamsAPI.api().getManager().getTeamForPlayer(player);
    }

    public static Optional<UUID> poolKey(ServerPlayer player) {
        return teamFor(player).map(Team::getId);
    }

    public static Optional<UUID> poolKeyFor(UUID playerId) {
        if (!FTBTeamsAPI.api().isManagerLoaded()) {
            return Optional.empty();
        }
        return FTBTeamsAPI.api().getManager().getTeamForPlayerID(playerId).map(Team::getId);
    }
}
