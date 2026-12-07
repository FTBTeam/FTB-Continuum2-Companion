package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestMenu;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = StockKeeperRequestMenu.class, remap = false)
public abstract class StockKeeperRequestMenuSlotsMixin {
    private static final ResourceLocation CONTINUUM2$REQUEST_MENU =
            ResourceLocation.fromNamespaceAndPath("create", "stock_keeper_request");

    @Inject(method = "create", at = @At("HEAD"), cancellable = true)
    private static void continuum2$matchClientSlots(
            int id, Inventory inv, StockTickerBlockEntity be, CallbackInfoReturnable<AbstractContainerMenu> cir) {
        MenuType<?> type = BuiltInRegistries.MENU.get(CONTINUUM2$REQUEST_MENU);
        cir.setReturnValue(new StockKeeperRequestMenu(type, id, inv, be));
    }
}
