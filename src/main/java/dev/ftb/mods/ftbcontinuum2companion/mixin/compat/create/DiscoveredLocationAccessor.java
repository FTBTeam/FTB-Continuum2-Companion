package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.track.TrackMaterial;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = TrackNodeLocation.DiscoveredLocation.class, remap = false)
public interface DiscoveredLocationAccessor {
    @Accessor("materialA")
    TrackMaterial continuum2$getMaterialA();
}
