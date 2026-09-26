package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.Collection;
import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.simibubi.create.AllSoundEvents", remap = false)
public class AllSoundEventsPrepareMixin {
    @WrapOperation(
            method = "prepare",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"),
            require = 0)
    private static Collection<?> continuum2$snapshotSoundEntries(Map<?, ?> all, Operation<Collection<?>> original) {
        List<Object> snapshot = new ArrayList<>();
        for (int attempt = 0; attempt < 256; attempt++) {
            snapshot = new ArrayList<>();
            try {
                for (Object entry : original.call(all)) {
                    snapshot.add(entry);
                }
                return snapshot;
            } catch (ConcurrentModificationException | ArrayIndexOutOfBoundsException race) {
                Thread.onSpinWait();
            }
        }
        return snapshot;
    }
}
