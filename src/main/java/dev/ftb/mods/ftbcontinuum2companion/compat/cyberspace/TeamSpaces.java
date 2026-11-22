package dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace;

import cyberspace.CyberspaceAccessData;
import cyberspace.CyberspacePermissionData;
import cyberspace.CyberspaceRegions;
import cyberspace.CyberspaceTeleport;
import cyberspace.CyberspaceVisitorLocationData;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.event.PlayerJoinedPartyTeamEvent;
import dev.ftb.mods.ftbteams.api.event.PlayerLeftPartyTeamEvent;
import dev.ftb.mods.ftbteams.api.event.TeamEvent;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;

public final class TeamSpaces {
    public enum Claim {
        DONE,
        NO_TEAM,
        NO_AREA
    }

    private TeamSpaces() {}

    public static void init() {
        TeamEvent.PLAYER_JOINED_PARTY.register(TeamSpaces::onJoinedParty);
        TeamEvent.PLAYER_LEFT_PARTY.register(TeamSpaces::onLeftParty);
        NeoForge.EVENT_BUS.addListener(TeamSpaceCommands::register);
    }

    @Nullable
    public static UUID key(@Nullable UUID id) {
        if (id == null || !FTBTeamsAPI.api().isManagerLoaded()) {
            return id;
        }
        return FTBTeamsAPI.api()
                .getManager()
                .getTeamForPlayerID(id)
                .filter(Team::isPartyTeam)
                .map(Team::getId)
                .orElse(id);
    }

    public static boolean sameSpace(@Nullable UUID a, @Nullable Object b) {
        if (a == null || !(b instanceof UUID other)) {
            return false;
        }
        return a.equals(other) || key(a).equals(key(other));
    }

    public static boolean teammates(ServerPlayer a, ServerPlayer b) {
        return !a.getUUID().equals(b.getUUID()) && sameSpace(a.getUUID(), b.getUUID());
    }

    public static Optional<Team> party(UUID key) {
        if (!FTBTeamsAPI.api().isManagerLoaded()) {
            return Optional.empty();
        }
        return FTBTeamsAPI.api().getManager().getTeamByID(key).filter(Team::isPartyTeam);
    }

    public static Set<UUID> partyMembers(UUID key) {
        return party(key).map(Team::getMembers).orElse(Set.of());
    }

    public static void moveSettings(UUID from, UUID to) {
        MinecraftServer server = server();
        if (server == null) {
            return;
        }
        store(CyberspacePermissionData.get(server)).continuum2$move(from, to);
        store(CyberspaceVisitorLocationData.get(server)).continuum2$move(from, to);
    }

    public static boolean reset(MinecraftServer server, UUID id) {
        UUID key = key(id);
        CyberspaceAccessData data = CyberspaceAccessData.get(server);
        int slot = data.getSlot(key);
        if (slot < 0) {
            return false;
        }
        evict(server, slot, "continuum2.cyberspace.reset.notice");
        store(CyberspaceVisitorLocationData.get(server)).continuum2$reset(key);
        store(data).continuum2$reset(key);
        return true;
    }

    public static Claim claim(MinecraftServer server, UUID id) {
        UUID key = key(id);
        if (key == null || key.equals(id)) {
            return Claim.NO_TEAM;
        }
        TeamSpaceStore slots = store(CyberspaceAccessData.get(server));
        int own = slots.continuum2$slot(id);
        if (own < 0) {
            return Claim.NO_AREA;
        }
        evict(server, own, "continuum2.cyberspace.claim.notice");
        evict(server, slots.continuum2$slot(key), "continuum2.cyberspace.claim.notice");
        TeamSpaceStore visits = store(CyberspaceVisitorLocationData.get(server));
        visits.continuum2$reset(id);
        visits.continuum2$reset(key);
        slots.continuum2$swap(id, key);
        return Claim.DONE;
    }

    public static int refuseTeammate(ServerPlayer player, ServerPlayer teammate) {
        player.sendSystemMessage(Component.translatable("continuum2.cyberspace.teammate", teammate.getDisplayName()));
        return 0;
    }

    private static void evict(MinecraftServer server, int slot, String notice) {
        if (slot < 0) {
            return;
        }
        CyberspaceRegions.Region region = CyberspaceRegions.fromSlot(slot);
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            if (player.level().dimension().equals(CyberspaceTeleport.CYBERSPACE_DIMENSION)
                    && region.contains(player.getX(), player.getZ())) {
                CyberspaceTeleport.exitCyberspace(player);
                player.sendSystemMessage(Component.translatable(notice));
            }
        }
    }

    private static void onJoinedParty(PlayerJoinedPartyTeamEvent event) {
        ServerPlayer player = event.getPlayer();
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        CyberspaceAccessData data = CyberspaceAccessData.get(server);
        UUID team = event.getTeam().getId();
        data.revokeAccess(team, player.getUUID());
        data.declineInvite(team, player.getUUID());
    }

    private static void onLeftParty(PlayerLeftPartyTeamEvent event) {
        Team team = event.getTeam();
        MinecraftServer server = server();
        if (!event.getTeamDeleted() || team == null || server == null) {
            return;
        }
        CyberspaceAccessData data = CyberspaceAccessData.get(server);
        if (data.getSlot(team.getId()) < 0) {
            return;
        }
        store(data).continuum2$move(team.getId(), event.getPlayerId());
        moveSettings(team.getId(), event.getPlayerId());
    }

    @Nullable
    private static MinecraftServer server() {
        return FTBTeamsAPI.api().isManagerLoaded()
                ? FTBTeamsAPI.api().getManager().getServer()
                : null;
    }

    private static TeamSpaceStore store(Object data) {
        return (TeamSpaceStore) data;
    }
}
