package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = TrackGraph.class, remap = false)
public interface TrackGraphAccessor {
    @Accessor("connectionsByNode")
    Map<TrackNode, Map<TrackNode, TrackEdge>> continuum2$getConnectionsByNode();
}
