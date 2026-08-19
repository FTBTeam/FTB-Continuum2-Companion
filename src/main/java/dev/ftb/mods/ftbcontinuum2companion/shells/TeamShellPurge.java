package dev.ftb.mods.ftbcontinuum2companion.shells;

import java.util.UUID;

import javax.annotation.Nullable;

import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.event.PlayerLeftPartyTeamEvent;
import dev.ftb.mods.ftbteams.api.event.TeamEvent;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TeamShellPurge {
    private static final Logger LOGGER = LoggerFactory.getLogger(TeamShellPurge.class);
    private static final int SETTLE_TICKS = 5;

    private static boolean basesLoaded;

    private TeamShellPurge() {
    }

    public static void init() {
        basesLoaded = ModList.get().isLoaded("ftbteambases");
        TeamEvent.PLAYER_LEFT_PARTY.register(TeamShellPurge::onPlayerLeftParty);
        NeoForge.EVENT_BUS.addListener(TeamShellPurge::onPlayerLoggedIn);
    }

    private static void onPlayerLeftParty(PlayerLeftPartyTeamEvent event) {
        Team team = event.getTeam();
        UUID playerId = event.getPlayerId();
        ServerPlayer player = event.getPlayer();
        MinecraftServer server = player != null ? player.getServer() : teamServer();
        if (server == null) {
            LOGGER.warn("[shells] {} left team {} but no server was available; their shells were left in place",
                playerId, team == null ? null : team.getId());
            return;
        }

        if (player == null) {
            ShellPurgeQueue.get(server).enqueue(playerId);
            LOGGER.info("[shells] {} left their team while offline; queued a shell wipe for their next login", playerId);
            return;
        }

        if (basesLoaded) {
            LobbyReturn.grantTravel(player);
        }
        defer(server, playerId, "leaving their team");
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
        if (queue.isEmpty() || !queue.take(player.getUUID())) {
            return;
        }
        defer(server, player.getUUID(), "logging in after being removed from a team");
    }

    private static void defer(MinecraftServer server, UUID playerId, String reason) {
        server.tell(new TickTask(server.getTickCount() + SETTLE_TICKS, () -> {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null || player.isRemoved()) {
                ShellPurgeQueue.get(server).enqueue(playerId);
                LOGGER.info("[shells] {} went offline before their shell wipe ran; re-queued for next login", playerId);
                return;
            }
            purgeAll(server, player, reason);
            if (basesLoaded) {
                LobbyReturn.ensureInLobby(player);
            }
        }));
    }

    private static void purgeAll(MinecraftServer server, ServerPlayer player, String reason) {
        CommandSourceStack source = server.createCommandSourceStack()
            .withPermission(4)
            .withSuppressedOutput();

        int purged;
        try {
            purged = server.getCommands().getDispatcher()
                .execute("neosync purge " + player.getScoreboardName(), source);
        } catch (Exception e) {
            LOGGER.error("[shells] failed to wipe {}'s shells after {}: {}", player.getScoreboardName(), reason,
                e.toString());
            return;
        }

        if (purged > 0) {
            LOGGER.info("[shells] wiped {} shell(s) belonging to {} after {}", purged, player.getScoreboardName(),
                reason);
        }
    }

    @Nullable
    private static MinecraftServer teamServer() {
        return FTBTeamsAPI.api().isManagerLoaded() ? FTBTeamsAPI.api().getManager().getServer() : null;
    }
}
