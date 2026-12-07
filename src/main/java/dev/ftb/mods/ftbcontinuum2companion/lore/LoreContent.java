package dev.ftb.mods.ftbcontinuum2companion.lore;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class LoreContent {
    public static final DeferredBlock<UnloggedVaultBlock> UNLOGGED_VAULT = CompanionRegistries.BLOCKS.register(
            "unlogged_vault",
            () -> new UnloggedVaultBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .sound(SoundType.NETHERITE_BLOCK)));

    public static final DeferredItem<Item> BRITTLE_LOG_PAGES = pages("brittle_log_pages");
    public static final DeferredItem<Item> BRITTLE_SURVEY_PAGES = pages("brittle_survey_pages");

    private LoreContent() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(LoreContent::buildCreativeTabs);
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(BRITTLE_LOG_PAGES.get());
            event.accept(BRITTLE_SURVEY_PAGES.get());
        }
    }

    private static DeferredItem<Item> pages(String name) {
        return CompanionRegistries.ITEMS.register(
                name, () -> new LorePagesItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    }

    private static final class LorePagesItem extends Item {
        private LorePagesItem(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(
                ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
        }
    }
}
