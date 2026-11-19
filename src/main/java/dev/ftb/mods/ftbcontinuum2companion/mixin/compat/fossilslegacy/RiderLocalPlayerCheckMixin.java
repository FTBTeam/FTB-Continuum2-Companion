package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.fossilslegacy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import willatendo.fossilslegacy.server.entity.entities.dinosaur.cretaceous.Futabasaurus;
import willatendo.fossilslegacy.server.entity.entities.dinosaur.cretaceous.Pteranodon;

@Mixin(
        value = {Pteranodon.class, Futabasaurus.class},
        remap = false)
public abstract class RiderLocalPlayerCheckMixin {
    @WrapOperation(
            method = {"handleRiding", "creatureFloat"},
            at = @At(value = "CONSTANT", args = "classValue=net/minecraft/client/player/LocalPlayer", ordinal = 0),
            require = 1)
    private boolean continuum2$testLocalPlayerOnClientOnly(Object passenger, Operation<Boolean> original) {
        return passenger instanceof Player player && player.isLocalPlayer() && original.call(passenger);
    }
}
