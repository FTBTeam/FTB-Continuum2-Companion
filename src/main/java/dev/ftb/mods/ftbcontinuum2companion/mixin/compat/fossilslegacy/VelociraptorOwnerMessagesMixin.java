package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.fossilslegacy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import willatendo.fossilslegacy.server.entity.entities.dinosaur.cretaceous.Velociraptor;
import willatendo.fossilslegacy.server.entity.util.interfaces.SpeakerType;

@Mixin(value = Velociraptor.class, remap = false)
public abstract class VelociraptorOwnerMessagesMixin {
    @WrapOperation(
            method = "hurt",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lwillatendo/fossilslegacy/server/entity/entities/dinosaur/cretaceous/Velociraptor;sendMessageToOwnerOrElseAll(Lwillatendo/fossilslegacy/server/entity/util/interfaces/SpeakerType;)V"),
            require = 1)
    private void continuum2$messageOwnerOnly(Velociraptor raptor, SpeakerType type, Operation<Void> original) {
        if (raptor.getOwner() instanceof Player) {
            original.call(raptor, type);
        }
    }
}
