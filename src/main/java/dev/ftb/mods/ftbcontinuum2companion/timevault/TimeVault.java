package dev.ftb.mods.ftbcontinuum2companion.timevault;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultStorage;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultTeams;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.EraSync;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import dev.ftb.mods.ftbcontinuum2companion.timevault.menu.TimeVaultMenu;
import dev.ftb.mods.ftbcontinuum2companion.verifier.VerifierIgnores;
import dev.ftb.mods.ftbcontinuum2companion.verifier.VerifierMachines;
import dev.ftb.mods.ftbcontinuum2companion.verifier.VerifierSeeds;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.ItemStackedOnOtherEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class TimeVault {
    public static final Map<TimeVaultTier, DeferredBlock<TimeVaultBlock>> VAULT_BLOCKS = registerVaultBlocks();
    public static final Map<TimeVaultTier, DeferredItem<BlockItem>> VAULT_ITEMS = registerVaultItems();

    public static final DeferredItem<TemporalAnomalyItem> TEMPORAL_ANOMALY = CompanionRegistries.ITEMS.register(
            "temporal_anomaly", () -> new TemporalAnomalyItem(new Item.Properties().stacksTo(1)));

    public static final Supplier<BlockEntityType<TimeVaultBlockEntity>> TIME_VAULT_BLOCK_ENTITY =
            CompanionRegistries.BLOCK_ENTITY_TYPES.register(
                    "time_vault",
                    () -> BlockEntityType.Builder.of(
                                    TimeVaultBlockEntity::new,
                                    VAULT_BLOCKS.values().stream()
                                            .map(DeferredBlock::get)
                                            .toArray(Block[]::new))
                            .build(null));

    public static final Supplier<MenuType<TimeVaultMenu>> TIME_VAULT_MENU =
            CompanionRegistries.MENU_TYPES.register("time_vault", () -> IMenuTypeExtension.create(TimeVaultMenu::new));

    private TimeVault() {}

    private static Map<TimeVaultTier, DeferredBlock<TimeVaultBlock>> registerVaultBlocks() {
        Map<TimeVaultTier, DeferredBlock<TimeVaultBlock>> blocks = new EnumMap<>(TimeVaultTier.class);
        for (TimeVaultTier tier : TimeVaultTier.values()) {
            blocks.put(
                    tier,
                    CompanionRegistries.BLOCKS.register(
                            tier.path(),
                            () -> new TimeVaultBlock(
                                    tier,
                                    BlockBehaviour.Properties.of()
                                            .mapColor(MapColor.COLOR_CYAN)
                                            .strength(3.5F, 1200.0F)
                                            .sound(SoundType.DEEPSLATE_TILES))));
        }
        return blocks;
    }

    private static Map<TimeVaultTier, DeferredItem<BlockItem>> registerVaultItems() {
        Map<TimeVaultTier, DeferredItem<BlockItem>> items = new EnumMap<>(TimeVaultTier.class);
        VAULT_BLOCKS.forEach(
                (tier, block) -> items.put(tier, CompanionRegistries.ITEMS.registerSimpleBlockItem(block)));
        return items;
    }

    public static void init(IEventBus modBus) {
        TimeVaultSounds.init(modBus);
        EraSync.init(modBus);

        modBus.addListener(TimeVault::buildCreativeTabs);
        modBus.addListener(TimeVault::registerCapabilities);
        TimeVaultTeams.init();
        NeoForge.EVENT_BUS.addListener(TimeVaultStorage::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(TimeVaultStorage::onServerStopping);
        NeoForge.EVENT_BUS.addListener(TimeVault::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(TimeVault::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(TimeVault::onItemStackedOnOther);
        NeoForge.EVENT_BUS.addListener(TimeVaultBlock::onRightClickBlock);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                TIME_VAULT_BLOCK_ENTITY.get(),
                (blockEntity, side) -> blockEntity.itemHandler());
    }

    private static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new TimeVaultEras());
        event.addListener(new VerifierSeeds());
        event.addListener(new VerifierIgnores());
        event.addListener(new VerifierMachines());
    }

    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ItemEntity item && item.getItem().is(TEMPORAL_ANOMALY.get())) {
            event.setCanceled(true);
        }
    }

    private static void onItemStackedOnOther(ItemStackedOnOtherEvent event) {
        if (event.getPlayer().containerMenu instanceof TimeVaultMenu menu && menu.isVaultSlot(event.getSlot())) {
            if (menu.isVaultSlotLocked(event.getSlot().getContainerSlot())
                    || event.getCarriedItem().is(TEMPORAL_ANOMALY.get())
                    || event.getStackedOnItem().is(TEMPORAL_ANOMALY.get())) {
                event.setCanceled(true);
            }
        }
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            VAULT_ITEMS.values().forEach(item -> event.accept(item.get()));
        }
    }
}
