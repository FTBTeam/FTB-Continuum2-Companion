package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.replication;

import com.buuz135.replication.api.matter_fluid.IMatterTank;
import com.buuz135.replication.api.matter_fluid.MatterStack;
import com.buuz135.replication.api.network.IMatterTanksConsumer;
import com.buuz135.replication.network.MatterNetwork;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Comparator;
import java.util.stream.Stream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MatterNetwork.class, remap = false)
public abstract class MatterNetworkTankOrderMixin {
    @WrapOperation(
            method = "update(Lnet/minecraft/world/level/Level;)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ljava/util/stream/Stream;sorted(Ljava/util/Comparator;)Ljava/util/stream/Stream;"))
    private Stream<IMatterTanksConsumer> continuum2$preferMatchingTanks(
            Stream<IMatterTanksConsumer> tanks,
            Comparator<IMatterTanksConsumer> byPriority,
            Operation<Stream<IMatterTanksConsumer>> original,
            @Local IMatterTank inputTank) {
        MatterStack incoming = inputTank.getMatter();
        // Keep configured priorities and fill existing stacks first when priorities tie.
        return original.call(
                tanks,
                byPriority.thenComparing(consumer -> consumer.getTanks().stream()
                        .map(IMatterTank::getMatter)
                        .noneMatch(matter -> !matter.isEmpty() && matter.isMatterEqual(incoming))));
    }
}
