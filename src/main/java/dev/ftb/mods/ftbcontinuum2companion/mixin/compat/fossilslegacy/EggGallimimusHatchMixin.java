package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.fossilslegacy;

import dev.ftb.mods.ftbcontinuum2companion.dino.Dinosaurs;
import dev.ftb.mods.ftbcontinuum2companion.dino.GallimimusEntity;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import willatendo.fossilslegacy.server.entity.entities.Egg;

@Mixin(value = Egg.class, remap = false)
public abstract class EggGallimimusHatchMixin {
    @Unique
    private static final ResourceLocation CONTINUUM2$GALLIMIMUS =
            ResourceLocation.fromNamespaceAndPath("fossilslegacy", "gallimimus");

    @Inject(method = "getOffspring", at = @At("HEAD"), cancellable = true)
    private void continuum2$hatchCompanionGallimimus(Level level, CallbackInfoReturnable<Entity> cir) {
        Egg egg = (Egg) (Object) this;
        if (!egg.getEggVariant().is(CONTINUUM2$GALLIMIMUS)) {
            return;
        }
        GallimimusEntity gallimimus = Dinosaurs.GALLIMIMUS.get().create(level);
        if (gallimimus == null) {
            return;
        }
        UUID owner = egg.getOwnerUUID();
        if (owner == null) {
            Player nearest = level.getNearestPlayer(egg, 25.0);
            owner = nearest == null ? null : nearest.getUUID();
        }
        if (owner != null) {
            gallimimus.setTame(true, true);
            gallimimus.setOwnerUUID(owner);
        }
        cir.setReturnValue(gallimimus);
    }
}
