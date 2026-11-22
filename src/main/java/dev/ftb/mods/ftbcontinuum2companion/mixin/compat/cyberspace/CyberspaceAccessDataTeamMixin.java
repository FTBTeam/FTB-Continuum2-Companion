package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.cyberspace;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cyberspace.CyberspaceAccessData;
import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.TeamSpaceStore;
import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.TeamSpaces;
import dev.ftb.mods.ftbteams.api.Team;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.level.saveddata.SavedData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CyberspaceAccessData.class, remap = false)
public abstract class CyberspaceAccessDataTeamMixin extends SavedData implements TeamSpaceStore {
    @Shadow
    @Final
    private Map<UUID, Integer> playerSlots;

    @Shadow
    @Final
    private Map<UUID, Set<UUID>> trustedPlayers;

    @Shadow
    @Final
    private Map<UUID, Set<UUID>> pendingInvites;

    @Shadow
    @Final
    private Map<UUID, Double> lastOwnY;

    @Shadow
    @Final
    private Set<UUID> lockedSpaces;

    @Unique
    private boolean continuum2$fresh;

    @Shadow
    public abstract int getOrCreateSlot(UUID owner);

    @ModifyVariable(
            method = {
                "getOrCreateSlot",
                "getSlot",
                "getLastOwnY",
                "setLastOwnY",
                "isLocked",
                "setLocked",
                "hasAccess",
                "canEnter",
                "grantAccess",
                "revokeAccess",
                "revokeAllAccess",
                "getTrustedPlayers",
                "createInvite",
                "hasInvite",
                "acceptInvite",
                "declineInvite",
                "cancelAllInvitesFrom"
            },
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            require = 17)
    private UUID continuum2$teamKey(UUID owner) {
        return TeamSpaces.key(owner);
    }

    @WrapOperation(
            method = {"hasAccess", "canEnter", "grantAccess", "createInvite"},
            at = @At(value = "INVOKE", target = "Ljava/util/UUID;equals(Ljava/lang/Object;)Z"),
            require = 4)
    private boolean continuum2$teammatesAreOwners(UUID self, Object other, Operation<Boolean> original) {
        return original.call(self, other) || TeamSpaces.sameSpace(self, other);
    }

    @Inject(
            method = {"getOrCreateSlot", "getSlot"},
            at = @At("HEAD"),
            require = 2)
    private void continuum2$adoptMemberSpace(UUID owner, CallbackInfoReturnable<Integer> cir) {
        UUID key = TeamSpaces.key(owner);
        if (continuum2$fresh || key == null || playerSlots.containsKey(key)) {
            return;
        }
        Set<UUID> members = TeamSpaces.partyMembers(key);
        if (members.isEmpty()) {
            return;
        }
        UUID leader = TeamSpaces.party(key).map(Team::getOwner).orElse(null);
        UUID best = null;
        int bestScore = -1;
        int bestSlot = Integer.MAX_VALUE;
        for (UUID member : members) {
            Integer slot = playerSlots.get(member);
            if (slot == null) {
                continue;
            }
            Set<UUID> trusted = trustedPlayers.getOrDefault(member, Set.of());
            int score = member.equals(leader) ? 1 : 0;
            for (UUID other : members) {
                if (trusted.contains(other)) {
                    score += 2;
                }
            }
            if (score > bestScore || (score == bestScore && slot < bestSlot)) {
                best = member;
                bestScore = score;
                bestSlot = slot;
            }
        }
        if (best == null) {
            return;
        }
        continuum2$move(best, key);
        Set<UUID> trusted = trustedPlayers.get(key);
        if (trusted != null) {
            trusted.removeAll(members);
            if (trusted.isEmpty()) {
                trustedPlayers.remove(key);
            }
        }
        for (UUID member : members) {
            Set<UUID> inviters = pendingInvites.get(member);
            if (inviters == null) {
                continue;
            }
            inviters.remove(key);
            inviters.removeAll(members);
            if (inviters.isEmpty()) {
                pendingInvites.remove(member);
            }
        }
        TeamSpaces.moveSettings(best, key);
        setDirty();
    }

    @Override
    public void continuum2$move(UUID from, UUID to) {
        Integer slot = playerSlots.remove(from);
        if (slot == null) {
            return;
        }
        playerSlots.put(to, slot);
        Double y = lastOwnY.remove(from);
        if (y != null) {
            lastOwnY.put(to, y);
        } else {
            lastOwnY.remove(to);
        }
        lockedSpaces.remove(to);
        if (lockedSpaces.remove(from)) {
            lockedSpaces.add(to);
        }
        trustedPlayers.remove(to);
        Set<UUID> trusted = trustedPlayers.remove(from);
        if (trusted != null) {
            trusted.remove(to);
            if (!trusted.isEmpty()) {
                trustedPlayers.put(to, trusted);
            }
        }
        Iterator<Map.Entry<UUID, Set<UUID>>> invites = pendingInvites.entrySet().iterator();
        while (invites.hasNext()) {
            Map.Entry<UUID, Set<UUID>> invite = invites.next();
            Set<UUID> inviters = invite.getValue();
            boolean invited = inviters.remove(from);
            inviters.remove(to);
            if (invited && !invite.getKey().equals(to)) {
                inviters.add(to);
            }
            if (inviters.isEmpty()) {
                invites.remove();
            }
        }
        setDirty();
    }

    @Override
    public void continuum2$reset(UUID owner) {
        if (playerSlots.remove(owner) == null) {
            return;
        }
        lastOwnY.remove(owner);
        continuum2$fresh = true;
        try {
            getOrCreateSlot(owner);
        } finally {
            continuum2$fresh = false;
        }
    }

    @Override
    public int continuum2$slot(UUID owner) {
        return playerSlots.getOrDefault(owner, -1);
    }

    @Override
    public void continuum2$swap(UUID player, UUID team) {
        Integer own = playerSlots.remove(player);
        if (own == null) {
            return;
        }
        Integer shared = playerSlots.put(team, own);
        Double ownY = lastOwnY.remove(player);
        Double sharedY = lastOwnY.remove(team);
        if (ownY != null) {
            lastOwnY.put(team, ownY);
        }
        if (shared != null) {
            playerSlots.put(player, shared);
            if (sharedY != null) {
                lastOwnY.put(player, sharedY);
            }
        }
        setDirty();
    }

    @Redirect(
            method =
                    "save(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/CompoundTag;",
            at = @At(value = "INVOKE", target = "Lcyberspace/CyberspaceAccessData;getLastOwnY(Ljava/util/UUID;)D"))
    private double continuum2$saveStoredY(CyberspaceAccessData self, UUID owner) {
        return lastOwnY.getOrDefault(owner, 1.0);
    }

    @Redirect(
            method =
                    "save(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/CompoundTag;",
            at = @At(value = "INVOKE", target = "Lcyberspace/CyberspaceAccessData;isLocked(Ljava/util/UUID;)Z"))
    private boolean continuum2$saveStoredLock(CyberspaceAccessData self, UUID owner) {
        return lockedSpaces.contains(owner);
    }

    @Redirect(
            method =
                    "save(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/CompoundTag;",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcyberspace/CyberspaceAccessData;getTrustedPlayers(Ljava/util/UUID;)Ljava/util/Set;"))
    private Set<UUID> continuum2$saveStoredTrust(CyberspaceAccessData self, UUID owner) {
        return trustedPlayers.getOrDefault(owner, Set.of());
    }
}
