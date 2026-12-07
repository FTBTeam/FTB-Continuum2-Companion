package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.fossilslegacy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import willatendo.fossilslegacy.server.entity.entities.Dinosaur;
import willatendo.fossilslegacy.server.entity.util.interfaces.SpeakerType;

@Mixin(value = Dinosaur.class, remap = false)
public abstract class DinosaurOwnerMessagesMixin {
    @WrapOperation(
            method = "tick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lwillatendo/fossilslegacy/server/entity/entities/Dinosaur;sendMessageToOwnerOrElseAll(Lwillatendo/fossilslegacy/server/entity/util/interfaces/SpeakerType;)V"),
            require = 1)
    private void continuum2$messageOwnerOnly(Dinosaur dinosaur, SpeakerType type, Operation<Void> original) {
        if (dinosaur.getOwner() instanceof Player) {
            original.call(dinosaur, type);
        }
    }
}
