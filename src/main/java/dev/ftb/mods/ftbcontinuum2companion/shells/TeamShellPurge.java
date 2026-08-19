package dev.ftb.mods.ftbcontinuum2companion.shells;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.event.PlayerLeftPartyTeamEvent;
import dev.ftb.mods.ftbteams.api.event.TeamEvent;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TeamShellPurge {
    private static final Logger LOGGER = LoggerFactory.getLogger(TeamShellPurge.class);
    private static final String BASES_NAMESPACE = "ftbteambases";
    private static final String PRIVATE_DIM_PREFIX = "private_for_";

    private TeamShellPurge() {
    }

    public static void init() {
        TeamEvent.PLAYER_LEFT_PARTY.register(TeamShellPurge::onPlayerLeftParty);
        NeoForge.EVENT_BUS.addListener(TeamShellPurge::onPlayerLoggedIn);
    }

    private static void onPlayerLeftParty(PlayerLeftPartyTeamEvent event) {
        Team team = event.getTeam();
        if (team == null) {
            return;
        }

        ResourceLocation dimension = privateDimensionOf(team.getId());
        if (dimension == null) {
            return;
        }

        ServerPlayer player = event.getPlayer();
        UUID playerId = event.getPlayerId();
        MinecraftServer server = player != null ? player.getServer() : teamServer();
        if (server == null) {
            LOGGER.warn("[shells] {} left team {} but no server was available; shells in {} were left in place",
                playerId, team.getId(), dimension);
            return;
        }

        if (player == null) {
            ShellPurgeQueue.get(server).enqueue(playerId, dimension);
            LOGGER.info("[shells] {} left team {} while offline; queued a shell purge of {} for their next login",
                playerId, team.getId(), dimension);
            return;
        }

        purge(server, player, dimension);
    }

    private static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }

        ShellPurgeQueue queue = ShellPurgeQueue.get(server);
        if (queue.isEmpty()) {
            return;
        }

        List<ResourceLocation> dimensions = queue.take(player.getUUID());
        for (ResourceLocation dimension : dimensions) {
            purge(server, player, dimension);
        }
    }

    private static void purge(MinecraftServer server, ServerPlayer player, ResourceLocation dimension) {
        CommandSourceStack source = server.createCommandSourceStack()
            .withPermission(4)
            .withSuppressedOutput();
        String command = "neosync purge " + player.getUUID() + " " + dimension;

        int purged;
        try {
            purged = server.getCommands().getDispatcher().execute(command, source);
        } catch (Exception e) {
            LOGGER.error("[shells] failed to purge {}'s shells in {}: {}", player.getScoreboardName(), dimension,
                e.toString());
            return;
        }

        if (purged > 0) {
            LOGGER.info("[shells] purged {} shell(s) belonging to {} from {}", purged, player.getScoreboardName(),
                dimension);
        }
    }

    @Nullable
    private static ResourceLocation privateDimensionOf(UUID teamId) {
        return ResourceLocation.tryBuild(BASES_NAMESPACE, PRIVATE_DIM_PREFIX + teamId);
    }

    @Nullable
    private static MinecraftServer teamServer() {
        return FTBTeamsAPI.api().isManagerLoaded() ? FTBTeamsAPI.api().getManager().getServer() : null;
    }
}
