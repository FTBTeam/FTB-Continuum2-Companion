package dev.ftb.mods.ftbcontinuum2companion.mixin;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import net.minecraft.Util;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoggerChunkProgressListener.class)
public abstract class LoggerChunkProgressListenerMixin {
    @Shadow
    private long nextTickTime;

    @Inject(method = "onStatusChange", at = @At("HEAD"))
    private void continuum2$resyncProgressThrottle(
            ChunkPos chunkPos, @Nullable ChunkStatus chunkStatus, CallbackInfo ci) {
        if (!CompanionConfig.fixSpawnProgressLogSpam()) {
            return;
        }
        long now = Util.getMillis();
        if (now > this.nextTickTime) {
            this.nextTickTime = now - 1L;
        }
    }
}
