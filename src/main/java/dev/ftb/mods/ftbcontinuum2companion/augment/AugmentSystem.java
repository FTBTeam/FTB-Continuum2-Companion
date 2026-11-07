package dev.ftb.mods.ftbcontinuum2companion.augment;

import com.mojang.serialization.MapCodec;
import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.compat.IronsArtificeAugments;
import dev.ftb.mods.ftbcontinuum2companion.loot.FirstLootModifier;
import java.util.function.Supplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class AugmentSystem {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(
                    NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, CompanionRegistries.NAMESPACE);

    public static final Supplier<MapCodec<AugmentLootModifier>> AUGMENT_LOOT =
            LOOT_MODIFIERS.register("augment_loot", () -> AugmentLootModifier.CODEC);

    public static final Supplier<MapCodec<FirstLootModifier>> FIRST_LOOT =
            LOOT_MODIFIERS.register("first_loot", () -> FirstLootModifier.CODEC);

    private AugmentSystem() {}

    public static void init(IEventBus modBus) {
        AugmentAttributes.init(modBus);
        LOOT_MODIFIERS.register(modBus);
        modBus.addListener(AugmentNetwork::register);
        NeoForge.EVENT_BUS.addListener(AddReloadListenerEvent.class, e -> e.addListener(new AugmentRules()));
        AugmentLifecycle.init();
        AugmentCombat.init();
        AugmentSurvival.init();
        AugmentMovement.init();
        AugmentHarvest.init();
        if (ModList.get().isLoaded("irons_artifice")) {
            IronsArtificeAugments.init();
        }
    }
}
