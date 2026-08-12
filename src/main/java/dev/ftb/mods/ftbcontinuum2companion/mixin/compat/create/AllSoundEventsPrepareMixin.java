package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import java.util.ArrayList;
import java.util.Collection;
import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.simibubi.create.AllSoundEvents", remap = false)
public class AllSoundEventsPrepareMixin {
    @Redirect(
        method = "prepare",
        at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"),
        require = 0
    )
    private static Collection<?> continuum2$snapshotSoundEntries(Map<?, ?> all) {
        List<Object> snapshot = new ArrayList<>();
        for (int attempt = 0; attempt < 256; attempt++) {
            snapshot = new ArrayList<>();
            try {
                for (Object entry : all.values()) {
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
