package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.track.TrackPropagator;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityTrackLinker;
import java.util.ArrayList;
import java.util.Collection;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TrackPropagator.class, remap = false)
public abstract class TrackPropagatorGuardMixin {
    @WrapOperation(
            method = "onRailAdded",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/simibubi/create/content/trains/track/ITrackBlock;walkConnectedTracks(Lnet/minecraft/world/level/BlockGetter;Lcom/simibubi/create/content/trains/graph/TrackNodeLocation;Z)Ljava/util/Collection;"))
    private static Collection<TrackNodeLocation.DiscoveredLocation> continuum2$stopAtUnloadedRailChunks(
            BlockGetter reader,
            TrackNodeLocation location,
            boolean linear,
            Operation<Collection<TrackNodeLocation.DiscoveredLocation>> original) {
        if (LostCityTrackLinker.stopsAt(reader, location)) {
            return new ArrayList<>();
        }
        return original.call(reader, location, linear);
    }
}
