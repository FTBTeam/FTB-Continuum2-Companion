package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.cyberspace;

import cyberspace.CyberspacePermissionData;
import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.TeamSpaceStore;
import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.TeamSpaces;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.level.saveddata.SavedData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = CyberspacePermissionData.class, remap = false)
public abstract class CyberspacePermissionDataTeamMixin extends SavedData implements TeamSpaceStore {
    @Shadow
    @Final
    private Map<UUID, CyberspacePermissionData.VisitorPermissions> permissions;

    @ModifyVariable(
            method = {
                "getPermissions",
                "isAllowed",
                "setPermission",
                "resetToDefaults",
                "setFullAccess",
                "setBuilders",
                "setViewOnly"
            },
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            require = 7)
    private UUID continuum2$teamKey(UUID owner) {
        return TeamSpaces.key(owner);
    }

    @Override
    public void continuum2$move(UUID from, UUID to) {
        CyberspacePermissionData.VisitorPermissions moved = permissions.remove(from);
        boolean replaced = permissions.remove(to) != null;
        if (moved != null) {
            permissions.put(to, moved);
        }
        if (moved != null || replaced) {
            setDirty();
        }
    }
}
