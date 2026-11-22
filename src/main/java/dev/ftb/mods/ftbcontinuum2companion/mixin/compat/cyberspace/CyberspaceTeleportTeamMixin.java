package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.cyberspace;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cyberspace.CyberspaceAccessData;
import cyberspace.CyberspaceLocationData;
import cyberspace.CyberspaceRegions;
import cyberspace.CyberspaceTeleport;
import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.TeamSpaces;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CyberspaceTeleport.class, remap = false)
public abstract class CyberspaceTeleportTeamMixin {
    @WrapOperation(
            method = {
                "enterPlayerSpace",
                "returnHome",
                "kickAllVisitors",
                "saveCurrentPrivatePosition",
                "isInOwnCyberspace"
            },
            at = @At(value = "INVOKE", target = "Ljava/util/UUID;equals(Ljava/lang/Object;)Z"),
            require = 6)
    private static boolean continuum2$teammatesShareASpace(UUID self, Object other, Operation<Boolean> original) {
        return original.call(self, other) || TeamSpaces.sameSpace(self, other);
    }

    @WrapOperation(
            method = "teleportOwnWithoutPush",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcyberspace/CyberspaceLocationData;getOwnPosition(Ljava/util/UUID;)Lcyberspace/CyberspaceLocationData$SavedPosition;"))
    private static CyberspaceLocationData.SavedPosition continuum2$onlyPositionsInsideTheSpace(
            CyberspaceLocationData locations, UUID player, Operation<CyberspaceLocationData.SavedPosition> original) {
        CyberspaceLocationData.SavedPosition saved = original.call(locations, player);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (saved == null || server == null) {
            return saved;
        }
        int slot = CyberspaceAccessData.get(server).getSlot(player);
        if (slot < 0) {
            return saved;
        }
        return CyberspaceRegions.fromSlot(slot).contains(saved.x(), saved.z()) ? saved : null;
    }
}
