package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

public final class MiWrenchTool {
    public static final String MODERN_INDUSTRIALIZATION = "modern_industrialization";

    private static final ResourceLocation WRENCH =
            ResourceLocation.fromNamespaceAndPath(MODERN_INDUSTRIALIZATION, "wrench");

    private MiWrenchTool() {}

    public static void init(IEventBus modBus) {
        if (!ModList.get().isLoaded(MODERN_INDUSTRIALIZATION)) {
            return;
        }

        modBus.addListener(MiWrenchTool::modifyComponents);
    }

    private static void modifyComponents(ModifyDefaultComponentsEvent event) {
        Item wrench = BuiltInRegistries.ITEM.getOptional(WRENCH).orElse(Items.AIR);
        if (wrench == Items.AIR) {
            return;
        }

        event.modify(
                wrench,
                builder -> builder.set(
                        DataComponents.TOOL, Tiers.IRON.createToolProperties(BlockTags.MINEABLE_WITH_PICKAXE)));
    }
}
