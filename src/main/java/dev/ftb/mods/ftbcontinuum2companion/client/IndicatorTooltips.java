package dev.ftb.mods.ftbcontinuum2companion.client;

import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.IndicatorDefinition;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeinDefinition;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeins;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

public final class IndicatorTooltips {
    private static RegistryAccess cachedFor;
    private static Map<Block, List<ResourceLocation>> byBlock = Map.of();

    private IndicatorTooltips() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(IndicatorTooltips::onTooltip);
    }

    private static void onTooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof BlockItem blockItem)) {
            return;
        }
        List<ResourceLocation> veins = veins().get(blockItem.getBlock());
        if (veins == null) {
            return;
        }
        List<Component> lines = event.getToolTip();
        int at = Math.min(1, lines.size());
        for (ResourceLocation vein : veins) {
            lines.add(
                    at++,
                    Component.literal("ⓘ ")
                            .withStyle(ChatFormatting.GREEN)
                            .append(Component.translatable(
                                            "continuum2.tooltip.ore_indicator",
                                            veinName(vein).copy().withStyle(ChatFormatting.GOLD))
                                    .withStyle(ChatFormatting.WHITE)));
        }
    }

    private static Map<Block, List<ResourceLocation>> veins() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return Map.of();
        }
        RegistryAccess access = connection.registryAccess();
        if (access != cachedFor) {
            cachedFor = access;
            byBlock = build(access);
        }
        return byBlock;
    }

    private static Map<Block, List<ResourceLocation>> build(RegistryAccess access) {
        Registry<OreVeinDefinition> registry =
                access.registry(OreVeins.REGISTRY_KEY).orElse(null);
        if (registry == null) {
            return Map.of();
        }
        Map<Block, List<ResourceLocation>> out = new HashMap<>();
        for (Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition> entry : registry.entrySet()) {
            for (IndicatorDefinition indicator : entry.getValue().indicators()) {
                List<ResourceLocation> list = out.computeIfAbsent(indicator.block(), b -> new ArrayList<>());
                if (!list.contains(entry.getKey().location())) {
                    list.add(entry.getKey().location());
                }
            }
        }
        out.values().forEach(list -> list.sort(Comparator.comparing(ResourceLocation::toString)));
        return out;
    }

    private static Component veinName(ResourceLocation id) {
        String key = "ore_vein." + id.getNamespace() + "." + id.getPath().replace('/', '.');
        if (I18n.exists(key)) {
            return Component.translatable(key);
        }
        String path = id.getPath().replace('/', ' ').replace('_', ' ');
        StringBuilder sb = new StringBuilder();
        for (String word : path.split(" ")) {
            if (!word.isEmpty()) {
                sb.append(sb.isEmpty() ? "" : " ")
                        .append(word.substring(0, 1).toUpperCase(Locale.ROOT))
                        .append(word.substring(1));
            }
        }
        return Component.literal(sb.toString());
    }
}
