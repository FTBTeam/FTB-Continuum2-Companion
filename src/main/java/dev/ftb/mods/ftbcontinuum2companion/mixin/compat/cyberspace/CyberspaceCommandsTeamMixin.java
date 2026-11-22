package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.cyberspace;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cyberspace.CyberspaceCommands;
import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.TeamSpaces;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CyberspaceCommands.class, remap = false)
public abstract class CyberspaceCommandsTeamMixin {
    @Inject(
            method = {"invite", "accept", "decline", "visit", "revoke"},
            at = @At("HEAD"),
            cancellable = true,
            require = 5)
    private static void continuum2$teammatesAlreadyShare(
            ServerPlayer player, ServerPlayer other, CallbackInfoReturnable<Integer> cir) {
        if (TeamSpaces.teammates(player, other)) {
            cir.setReturnValue(TeamSpaces.refuseTeammate(player, other));
        }
    }

    @WrapOperation(
            method = "revoke",
            at = @At(value = "INVOKE", target = "Ljava/util/UUID;equals(Ljava/lang/Object;)Z", ordinal = 1))
    private static boolean continuum2$visitingTheTeamSpace(UUID self, Object other, Operation<Boolean> original) {
        return original.call(self, other) || TeamSpaces.sameSpace(self, other);
    }
}
