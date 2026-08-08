package dev.ftb.mods.ftbcontinuum2companion.timevault;

import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultStorage;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultTeams;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import dev.ftb.mods.ftbcontinuum2companion.timevault.menu.TimeVaultMenu;
import dev.ftb.mods.ftbcontinuum2companion.timevault.menu.TimeVaultViewContainer;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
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
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TimeVault {
    public static final String NAMESPACE = "continuum2";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NAMESPACE);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NAMESPACE);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NAMESPACE);
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
        DeferredRegister.create(Registries.MENU, NAMESPACE);

    public static final Map<TimeVaultTier, DeferredBlock<TimeVaultBlock>> VAULT_BLOCKS = new EnumMap<>(TimeVaultTier.class);
    public static final Map<TimeVaultTier, DeferredItem<BlockItem>> VAULT_ITEMS = new EnumMap<>(TimeVaultTier.class);

    static {
        for (TimeVaultTier tier : TimeVaultTier.values()) {
            DeferredBlock<TimeVaultBlock> block = BLOCKS.register(tier.path(), () ->
                new TimeVaultBlock(tier, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(3.5F, 1200.0F)
                    .sound(SoundType.DEEPSLATE_TILES)));
            VAULT_BLOCKS.put(tier, block);
            VAULT_ITEMS.put(tier, ITEMS.registerSimpleBlockItem(block));
        }
    }

    public static final DeferredItem<TemporalAnomalyItem> TEMPORAL_ANOMALY =
        ITEMS.register("temporal_anomaly", () -> new TemporalAnomalyItem(new Item.Properties().stacksTo(1)));

    public static final Supplier<BlockEntityType<TimeVaultBlockEntity>> TIME_VAULT_BLOCK_ENTITY =
        BLOCK_ENTITY_TYPES.register("time_vault", () ->
            BlockEntityType.Builder.of(TimeVaultBlockEntity::new,
                VAULT_BLOCKS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)
            ).build(null));

    public static final Supplier<MenuType<TimeVaultMenu>> TIME_VAULT_MENU =
        MENU_TYPES.register("time_vault", () -> IMenuTypeExtension.create(TimeVaultMenu::new));

    private TimeVault() {
    }

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITY_TYPES.register(modBus);
        MENU_TYPES.register(modBus);
        TimeVaultSounds.init(modBus);

        modBus.addListener(TimeVault::buildCreativeTabs);
        modBus.addListener(TimeVault::registerCapabilities);
        TimeVaultTeams.init();
        NeoForge.EVENT_BUS.addListener(TimeVaultStorage::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(TimeVaultStorage::onServerStopping);
        NeoForge.EVENT_BUS.addListener(TimeVault::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(TimeVault::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(TimeVault::onItemStackedOnOther);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TIME_VAULT_BLOCK_ENTITY.get(),
            (blockEntity, side) -> blockEntity.itemHandler());
    }

    private static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new TimeVaultEras());
    }

    /**
     * A Temporal Anomaly is a display placeholder and must never exist as a world item.
     * Anything that manages to drop one is removed on the spot.
     */
    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ItemEntity item && item.getItem().is(TEMPORAL_ANOMALY.get())) {
            event.setCanceled(true);
        }
    }

    /**
     * Fires before any mayPickup/mayPlace check, so backpacks and bags could otherwise
     * drain a locked vault slot directly.
     */
    private static void onItemStackedOnOther(ItemStackedOnOtherEvent event) {
        if (event.getPlayer().containerMenu instanceof TimeVaultMenu menu
            && event.getSlot().container instanceof TimeVaultViewContainer) {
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
