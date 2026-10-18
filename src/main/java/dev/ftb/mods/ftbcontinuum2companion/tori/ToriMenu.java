package dev.ftb.mods.ftbcontinuum2companion.tori;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public class ToriMenu extends AbstractContainerMenu {
    public static final int BUTTON_REDIRECT = 0;
    public static final int BUTTON_ACKNOWLEDGE = 1;
    public static final int BUTTON_SELECT = 100;
    public static final int WIDTH = 256;
    public static final int HEIGHT = 222;
    public static final int CHIP_X = 147;
    public static final int CHIP_Y = 84;
    private static final int DATA = 10;

    private final BlockPos pos;
    private final ContainerData data;

    public ToriMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos(), new ItemStackHandler(1), new SimpleContainerData(DATA));
    }

    public ToriMenu(int containerId, Inventory inventory, ToriBlockEntity tori) {
        this(containerId, inventory, tori.getBlockPos(), tori.chip(), serverData(tori));
    }

    private ToriMenu(int containerId, Inventory inventory, BlockPos pos, ItemStackHandler chip, ContainerData data) {
        super(Tori.MENU.get(), containerId);
        this.pos = pos;
        this.data = data;
        addSlot(new SlotItemHandler(chip, 0, CHIP_X, CHIP_Y));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 48 + column * 18, 140 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 48 + column * 18, 198));
        }
        addDataSlots(data);
    }

    private static ContainerData serverData(ToriBlockEntity tori) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                long eu = tori.euStored();
                return switch (index) {
                    case 0 -> tori.status().ordinal();
                    case 1 -> tori.progress() & 0xFFFF;
                    case 2 -> (tori.progress() >>> 16) & 0xFFFF;
                    case 3 -> tori.chronons();
                    case 4 -> tori.linked() ? 1 : 0;
                    case 5 -> selectedIndex(tori);
                    case 6 -> (int) (eu & 0xFFFF);
                    case 7 -> (int) ((eu >>> 16) & 0xFFFF);
                    case 8 -> (int) ((eu >>> 32) & 0xFFFF);
                    case 9 -> (int) ((eu >>> 48) & 0xFFFF);
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return DATA;
            }
        };
    }

    private static int selectedIndex(ToriBlockEntity tori) {
        if (tori.getLevel() == null || tori.selected() == null) {
            return 0;
        }
        List<RecipeHolder<MeteorRecipe>> meteors = Tori.meteors(tori.getLevel().getRecipeManager());
        for (int i = 0; i < meteors.size(); i++) {
            if (meteors.get(i).id().equals(tori.selected())) {
                return i + 1;
            }
        }
        return 0;
    }

    private int raw(int index) {
        return data.get(index) & 0xFFFF;
    }

    public BlockPos pos() {
        return pos;
    }

    public ToriStatus status() {
        return ToriStatus.byOrdinal(raw(0));
    }

    public int progress() {
        return raw(1) | raw(2) << 16;
    }

    public int chronons() {
        return raw(3);
    }

    public boolean linked() {
        return raw(4) == 1;
    }

    public int selectedIndex() {
        return raw(5) - 1;
    }

    public long euStored() {
        return (long) raw(6) | (long) raw(7) << 16 | (long) raw(8) << 32 | (long) raw(9) << 48;
    }

    public ItemStack chip() {
        return slots.getFirst().getItem();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player.level().getBlockEntity(pos) instanceof ToriBlockEntity tori)
                || !(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        if (id == BUTTON_REDIRECT) {
            tori.redirect(serverPlayer);
        } else if (id == BUTTON_ACKNOWLEDGE) {
            tori.acknowledge();
        } else if (id >= BUTTON_SELECT) {
            tori.select(id - BUTTON_SELECT);
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!stack.is(Tori.CHIP.get()) || !moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockEntity(pos) instanceof ToriBlockEntity && player.canInteractWithBlock(pos, 4.0);
    }
}
