package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackMaterial;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import net.createmod.catnip.data.Couple;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TrackGraph.class, remap = false)
public abstract class TrackGraphIntersectionScanMixin {
    @Shadow
    Map<TrackNodeLocation, TrackNode> nodes;

    @Shadow
    public abstract boolean putConnection(TrackNode node1, TrackNode node2, TrackEdge edge);

    @Shadow
    public abstract void markDirty();

    @Inject(method = "connectNodes", at = @At("HEAD"), cancellable = true)
    private void continuum2$connectNodes(
            LevelAccessor reader,
            TrackNodeLocation.DiscoveredLocation location,
            TrackNodeLocation.DiscoveredLocation location2,
            @Nullable BezierConnection turn,
            CallbackInfo ci) {
        ci.cancel();
        TrackGraph self = (TrackGraph) (Object) this;
        TrackNode node1 = nodes.get(location);
        TrackNode node2 = nodes.get(location2);
        boolean bezier = turn != null;
        TrackMaterial material =
                bezier ? turn.getMaterial() : ((DiscoveredLocationAccessor) location2).continuum2$getMaterialA();
        TrackEdge edge = new TrackEdge(node1, node2, turn, material);
        TrackEdge edge2 = new TrackEdge(node2, node1, bezier ? turn.secondary() : null, material);

        if (!edge.isInterDimensional()) {
            ResourceKey<Level> dimension = node1.getLocation().dimension;
            for (TrackGraph graph : Create.RAILWAYS.trackNetworks.values()) {
                boolean same = graph == self;
                for (Map.Entry<TrackNode, Map<TrackNode, TrackEdge>> from : ((TrackGraphAccessor) graph)
                        .continuum2$getConnectionsByNode()
                        .entrySet()) {
                    TrackNode otherNode1 = from.getKey();
                    if (otherNode1.getLocation().dimension != dimension) {
                        continue;
                    }
                    if (same && (otherNode1 == node1 || otherNode1 == node2)) {
                        continue;
                    }
                    for (Map.Entry<TrackNode, TrackEdge> entry : from.getValue().entrySet()) {
                        TrackNode otherNode2 = entry.getKey();
                        TrackEdge otherEdge = entry.getValue();
                        if (same && (otherNode2 == node1 || otherNode2 == node2)) {
                            continue;
                        }
                        if (otherEdge.isInterDimensional()) {
                            continue;
                        }
                        boolean otherTurn = otherEdge.isTurn();
                        if (!bezier && !otherTurn) {
                            continue;
                        }
                        if (otherTurn && otherEdge.getTurn().isPrimary()) {
                            continue;
                        }
                        Collection<double[]> intersections =
                                edge.getIntersection(node1, node2, otherEdge, otherNode1, otherNode2);
                        if (intersections.isEmpty()) {
                            continue;
                        }
                        UUID id = UUID.randomUUID();
                        for (double[] intersection : intersections) {
                            double s = intersection[0];
                            double t = intersection[1];
                            edge.getEdgeData().addIntersection(self, id, s, otherNode1, otherNode2, t);
                            edge2.getEdgeData()
                                    .addIntersection(self, id, edge.getLength() - s, otherNode1, otherNode2, t);
                            otherEdge.getEdgeData().addIntersection(graph, id, t, node1, node2, s);
                            TrackEdge otherEdge2 = graph.getConnection(Couple.create(otherNode2, otherNode1));
                            if (otherEdge2 != null) {
                                otherEdge2
                                        .getEdgeData()
                                        .addIntersection(graph, id, otherEdge.getLength() - t, node1, node2, s);
                            }
                        }
                    }
                }
            }
        }

        putConnection(node1, node2, edge);
        putConnection(node2, node1, edge2);
        Create.RAILWAYS.sync.edgeAdded(self, node1, node2, edge);
        Create.RAILWAYS.sync.edgeAdded(self, node2, node1, edge2);
        markDirty();
    }
}
