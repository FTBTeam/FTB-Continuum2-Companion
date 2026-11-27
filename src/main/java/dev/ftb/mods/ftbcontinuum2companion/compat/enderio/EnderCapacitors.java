package dev.ftb.mods.ftbcontinuum2companion.compat.enderio;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class EnderCapacitors {
    private static final Logger LOGGER = LoggerFactory.getLogger(EnderCapacitors.class);
    private static final String ENDERIO = "enderio";
    private static final ResourceLocation CAPACITOR_DATA =
            ResourceLocation.fromNamespaceAndPath(ENDERIO, "capacitor_data");

    private record Tier(DeferredItem<Item> item, float base) {}

    private static final List<Tier> TIERS = List.of(
            new Tier(CompanionRegistries.ITEMS.registerSimpleItem("titanium_iridium_capacitor"), 4.0F),
            new Tier(CompanionRegistries.ITEMS.registerSimpleItem("tungstensteel_capacitor"), 5.0F),
            new Tier(CompanionRegistries.ITEMS.registerSimpleItem("superconducting_capacitor"), 6.0F));

    private EnderCapacitors() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(EnderCapacitors::buildCreativeTabs);
        if (ModList.get().isLoaded(ENDERIO)) {
            modBus.addListener(EnderCapacitors::modifyComponents);
        }
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            TIERS.forEach(tier -> event.accept(tier.item().get()));
        }
    }

    private static void modifyComponents(ModifyDefaultComponentsEvent event) {
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(CAPACITOR_DATA);
        if (type == null) {
            LOGGER.error("[continuum2] {} is not registered, so the pack capacitors do nothing", CAPACITOR_DATA);
            return;
        }
        TIERS.forEach(tier -> apply(event, type, tier));
    }

    private static <T> void apply(ModifyDefaultComponentsEvent event, DataComponentType<T> type, Tier tier) {
        Codec<T> codec = type.codec();
        if (codec == null) {
            return;
        }
        JsonObject json = new JsonObject();
        json.addProperty("base", tier.base());
        json.add("specializations", new JsonObject());
        codec.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> LOGGER.error(
                        "[continuum2] capacitor data for {}: {}", tier.item().getId(), error))
                .ifPresent(value -> event.modify(tier.item().get(), builder -> builder.set(type, value)));
    }
}
