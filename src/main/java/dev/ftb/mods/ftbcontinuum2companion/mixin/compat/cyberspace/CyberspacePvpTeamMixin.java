package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.cyberspace;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cyberspace.CyberspaceIndirectPvpProtection;
import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.TeamSpaces;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CyberspaceIndirectPvpProtection.class, remap = false)
public abstract class CyberspacePvpTeamMixin {
    @WrapOperation(
            method = "onIncomingDamage",
            at = @At(value = "INVOKE", target = "Ljava/util/UUID;equals(Ljava/lang/Object;)Z", ordinal = 1))
    private static boolean continuum2$teammatesAreOwners(UUID self, Object other, Operation<Boolean> original) {
        return original.call(self, other) || TeamSpaces.sameSpace(self, other);
    }
}
