package dev.ftb.mods.ftbcontinuum2companion.admin;

import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVault;

import java.util.function.Supplier;

import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class AdminSuperCoil {
    public static final DeferredBlock<AdminSuperCoilBlock> BLOCK =
        TimeVault.BLOCKS.register("admin_super_coil", () -> new AdminSuperCoilBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE)
            .strength(-1.0F, 3600000.0F)
            .noLootTable()
            .noOcclusion()
            .sound(SoundType.METAL)));

    public static final DeferredItem<BlockItem> ITEM = TimeVault.ITEMS.registerSimpleBlockItem(BLOCK);

    public static final Supplier<BlockEntityType<AdminSuperCoilBlockEntity>> BLOCK_ENTITY =
        TimeVault.BLOCK_ENTITY_TYPES.register("admin_super_coil", () ->
            BlockEntityType.Builder.of(AdminSuperCoilBlockEntity::new, BLOCK.get()).build(null));

    public static final Supplier<MenuType<AdminSuperCoilMenu>> MENU =
        TimeVault.MENU_TYPES.register("admin_super_coil", () -> IMenuTypeExtension.create(AdminSuperCoilMenu::new));

    private AdminSuperCoil() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(AdminSuperCoil::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, BLOCK_ENTITY.get(),
            (blockEntity, side) -> blockEntity.energyView());
    }
}
