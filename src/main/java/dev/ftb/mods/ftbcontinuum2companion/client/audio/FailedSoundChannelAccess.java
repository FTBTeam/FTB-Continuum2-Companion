package dev.ftb.mods.ftbcontinuum2companion.client.audio;

import net.minecraft.client.sounds.ChannelAccess;

public interface FailedSoundChannelAccess {
    void continuum2$releaseFailedHandle(ChannelAccess.ChannelHandle handle);
}
