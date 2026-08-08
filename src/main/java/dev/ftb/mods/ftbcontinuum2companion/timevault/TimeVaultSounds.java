package dev.ftb.mods.ftbcontinuum2companion.timevault;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sound events are registered under continuum2 so a resource pack can replace them, but the
 * definitions in sounds.json point at existing vanilla sound files rather than shipping audio.
 */
public final class TimeVaultSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
        DeferredRegister.create(Registries.SOUND_EVENT, TimeVault.NAMESPACE);

    public static final Supplier<SoundEvent> OPEN = register("block.time_vault.open");
    public static final Supplier<SoundEvent> CLOSE = register("block.time_vault.close");
    public static final Supplier<SoundEvent> DENIED = register("block.time_vault.denied");

    private TimeVaultSounds() {
    }

    private static Supplier<SoundEvent> register(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath(TimeVault.NAMESPACE, path)));
    }

    public static void init(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
