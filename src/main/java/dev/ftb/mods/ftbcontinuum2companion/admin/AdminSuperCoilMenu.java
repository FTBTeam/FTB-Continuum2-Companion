package dev.ftb.mods.ftbcontinuum2companion.admin;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public class AdminSuperCoilMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private int rate;

    public AdminSuperCoilMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos(), buf.readInt());
    }

    public AdminSuperCoilMenu(int containerId, Inventory inventory, BlockPos pos, int rate) {
        super(AdminSuperCoil.MENU.get(), containerId);
        this.pos = pos;
        this.rate = rate;
    }

    public BlockPos pos() {
        return pos;
    }

    public int getRate() {
        return rate;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!player.hasPermissions(2)) {
            return false;
        }
        int newRate = Math.max(1, id);
        rate = newRate;
        if (player.level().getBlockEntity(pos) instanceof AdminSuperCoilBlockEntity coil) {
            coil.setRate(newRate);
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.hasPermissions(2)
            && player.level().getBlockEntity(pos) instanceof AdminSuperCoilBlockEntity
            && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
