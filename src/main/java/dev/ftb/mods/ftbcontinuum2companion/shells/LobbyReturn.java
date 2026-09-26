package dev.ftb.mods.ftbcontinuum2companion.shells;

import dev.ftb.mods.ftbcontinuum2companion.travel.CrossEraTravelGuard;
import dev.ftb.mods.ftbteambases.config.StartupConfig;
import dev.ftb.mods.ftbteambases.data.bases.BaseInstanceManager;
import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LobbyReturn {
    private static final Logger LOGGER = LoggerFactory.getLogger(LobbyReturn.class);

    private LobbyReturn() {}

    public static void grantTravel(ServerPlayer player) {
        lobbyDimension()
                .ifPresent(
                        key -> CrossEraTravelGuard.grant(player, key.location().toString()));
    }

    public static void ensureInLobby(ServerPlayer player) {
        Optional<ResourceKey<Level>> lobby = lobbyDimension();
        if (lobby.isEmpty()) {
            LOGGER.warn(
                    "[shells] FTB Team Bases has no lobby dimension configured; {} was left in {}",
                    player.getScoreboardName(),
                    player.level().dimension().location());
            return;
        }
        if (player.level().dimension().equals(lobby.get())) {
            return;
        }

        grantTravel(player);
        if (!BaseInstanceManager.get(player.server).teleportToLobby(player)) {
            LOGGER.warn(
                    "[shells] could not send {} back to the lobby from {}",
                    player.getScoreboardName(),
                    player.level().dimension().location());
            return;
        }
        LOGGER.info("[shells] sent {} back to the lobby after leaving their team", player.getScoreboardName());
    }

    private static Optional<ResourceKey<Level>> lobbyDimension() {
        return StartupConfig.lobbyDimension();
    }
}
