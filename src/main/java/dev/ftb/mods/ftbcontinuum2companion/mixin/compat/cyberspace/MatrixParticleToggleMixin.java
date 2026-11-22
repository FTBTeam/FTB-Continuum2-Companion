package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.cyberspace;

import cyberspace.client.particle.CyberspaceDimensionParticlesParticle;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.SimpleParticleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CyberspaceDimensionParticlesParticle.CyberspaceDimensionParticlesParticleProvider.class, remap = false)
public abstract class MatrixParticleToggleMixin {
    @Inject(
            method =
                    "createParticle(Lnet/minecraft/core/particles/SimpleParticleType;Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"),
            cancellable = true)
    private void continuum2$hideMatrixParticles(
            SimpleParticleType type,
            ClientLevel level,
            double x,
            double y,
            double z,
            double xSpeed,
            double ySpeed,
            double zSpeed,
            CallbackInfoReturnable<Particle> cir) {
        if (!CompanionConfig.cyberspaceMatrixParticles()) {
            cir.setReturnValue(null);
        }
    }
}
