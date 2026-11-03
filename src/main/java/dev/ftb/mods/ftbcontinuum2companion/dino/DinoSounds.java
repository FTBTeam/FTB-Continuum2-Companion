package dev.ftb.mods.ftbcontinuum2companion.dino;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class DinoSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, CompanionRegistries.NAMESPACE);

    public static final Supplier<SoundEvent> GALLIMIMUS_AMBIENT = register("entity.gallimimus.ambient");
    public static final Supplier<SoundEvent> GALLIMIMUS_HURT = register("entity.gallimimus.hurt");
    public static final Supplier<SoundEvent> GALLIMIMUS_DEATH = register("entity.gallimimus.death");
    public static final Supplier<SoundEvent> GALLIMIMUS_ATTACK = register("entity.gallimimus.attack");
    public static final Supplier<SoundEvent> GALLIMIMUS_SPAWN = register("entity.gallimimus.spawn");
    public static final Supplier<SoundEvent> GALLIMIMUS_STEP = register("entity.gallimimus.step");
    public static final Supplier<SoundEvent> GALLIMIMUS_GALLOP = register("entity.gallimimus.gallop");
    public static final Supplier<SoundEvent> GALLIMIMUS_JUMP = register("entity.gallimimus.jump");
    public static final Supplier<SoundEvent> GALLIMIMUS_EAT = register("entity.gallimimus.eat");
    public static final Supplier<SoundEvent> BONE_WHISTLE = register("item.bone_whistle.use");

    private DinoSounds() {}

    private static Supplier<SoundEvent> register(String path) {
        return SOUNDS.register(
                path,
                () -> SoundEvent.createVariableRangeEvent(
                        ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, path)));
    }

    public static void init(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
