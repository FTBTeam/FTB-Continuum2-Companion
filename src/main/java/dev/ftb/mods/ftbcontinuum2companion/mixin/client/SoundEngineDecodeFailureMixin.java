package dev.ftb.mods.ftbcontinuum2companion.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.logging.LogUtils;
import dev.ftb.mods.ftbcontinuum2companion.client.audio.FailedSoundChannelAccess;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundEngine.class)
public abstract class SoundEngineDecodeFailureMixin {
    @Unique
    private static final Logger continuum2$LOGGER = LogUtils.getLogger();

    @Unique
    private final Set<ResourceLocation> continuum2$failedSounds = ConcurrentHashMap.newKeySet();

    @Shadow
    @Final
    private ChannelAccess channelAccess;

    @WrapOperation(
            method = "play",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ljava/util/concurrent/CompletableFuture;thenAccept(Ljava/util/function/Consumer;)Ljava/util/concurrent/CompletableFuture;"),
            require = 2,
            allow = 2)
    private <T> CompletableFuture<Void> continuum2$releaseOnDecodeFailure(
            CompletableFuture<T> future,
            Consumer<? super T> playback,
            Operation<CompletableFuture<Void>> original,
            @Local Sound sound,
            @Local ChannelAccess.ChannelHandle handle) {

        // Failed decodes never start playback, so vanilla's AL_STOPPED cleanup never sees them.
        return original.call(future, playback).whenComplete((ignored, failure) -> {
            if (failure != null) {
                ((FailedSoundChannelAccess) channelAccess).continuum2$releaseFailedHandle(handle);
                if (continuum2$failedSounds.add(sound.getPath())) {
                    continuum2$LOGGER.warn(
                            "Released sound channel after failing to decode {}", sound.getPath(), failure);
                }
            }
        });
    }

    @Inject(method = "reload", at = @At("HEAD"))
    private void continuum2$resetDecodeWarnings(CallbackInfo ci) {
        continuum2$failedSounds.clear();
    }
}
