package dev.ftb.mods.ftbcontinuum2companion.mixin.client;

import dev.ftb.mods.ftbcontinuum2companion.client.audio.FailedSoundChannelAccess;
import java.util.Set;
import java.util.concurrent.Executor;
import net.minecraft.client.sounds.ChannelAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ChannelAccess.class)
public abstract class ChannelAccessFailureMixin implements FailedSoundChannelAccess {
    @Shadow
    @Final
    private Set<ChannelAccess.ChannelHandle> channels;

    @Shadow
    @Final
    private Executor executor;

    @Override
    public void continuum2$releaseFailedHandle(ChannelAccess.ChannelHandle handle) {
        executor.execute(() -> {
            if (channels.remove(handle)) {
                handle.release();
            }
        });
    }
}
