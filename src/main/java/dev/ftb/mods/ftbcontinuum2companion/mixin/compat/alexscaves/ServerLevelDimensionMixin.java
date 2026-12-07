package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.alexscaves;

import dev.ftb.mods.ftbcontinuum2companion.compat.alexscaves.AlexsCavesDimensions;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelDimensionMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void continuum2$bindAlexsCavesDimension(CallbackInfo ci) {
        AlexsCavesDimensions.bind((ServerLevel) (Object) this);
    }
}
