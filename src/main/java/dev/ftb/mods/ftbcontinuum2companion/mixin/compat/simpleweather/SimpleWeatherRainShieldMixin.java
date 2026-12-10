package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.simpleweather;

import dev.ftb.mods.ftbcontinuum2companion.compat.simpleweather.RainShieldBridge;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// This mixin fixes integration with Irregular Implements rain shield SimpleWeathers rain,
// issue already reported for a while https://github.com/Berry-Club/Irregular-Implements/issues/79

@Pseudo
@Mixin(targets = "tv.soaryn.simpleweather.SimpleWeather$NeoBus", remap = false)
public interface SimpleWeatherRainShieldMixin {
    @Inject(method = "shouldNotPrecipitateAt", at = @At("RETURN"), cancellable = true, require = 0)
    private static void continuum2$respectRainShield(
            ClientLevel level,
            BlockPos.MutableBlockPos pos,
            Biome.Precipitation precipitation,
            CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && RainShieldBridge.isShielded(level, pos)) {
            cir.setReturnValue(true);
        }
    }
}
