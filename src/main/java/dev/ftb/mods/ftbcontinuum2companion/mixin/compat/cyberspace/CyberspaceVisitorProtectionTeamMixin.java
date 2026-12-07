package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.cyberspace;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cyberspace.CyberspaceVisitorPermissionProtection;
import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.TeamSpaces;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CyberspaceVisitorPermissionProtection.class, remap = false)
public abstract class CyberspaceVisitorProtectionTeamMixin {
    @WrapOperation(
            method = {"onRightClickBlock", "isAllowedForOwner"},
            at = @At(value = "INVOKE", target = "Ljava/util/UUID;equals(Ljava/lang/Object;)Z"),
            require = 2)
    private static boolean continuum2$teammatesAreNotVisitors(UUID self, Object other, Operation<Boolean> original) {
        return original.call(self, other) || TeamSpaces.sameSpace(self, other);
    }
}
