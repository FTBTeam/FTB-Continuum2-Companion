package dev.ftb.mods.ftbcontinuum2companion.timevault.menu;

import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVault;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVaultBlock;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVaultFrequency;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVaultSounds;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVaultTier;
import dev.ftb.mods.ftbcontinuum2companion.timevault.VaultRules;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TeamLookup;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import dev.ftb.mods.ftbteams.api.Team;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class TimeVaultMenu extends AbstractContainerMenu {
    public static final int MAX_VISIBLE_ROWS = 6;
    public static final int UNANCHORED_COLOR = 0x9AA0A6;

    private static final int HIDDEN_SLOT_Y = -2000;
    private static final int PLAYER_INV_SLOTS = 36;
    private static final int MAX_SYNCED_ERAS = 64;
    private static final StreamCodec<ByteBuf, List<EraSummary>> ERA_TABLE_STREAM_CODEC =
            EraSummary.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_SYNCED_ERAS));

    private final TimeVaultTier tier;
    private int scrollRow;
    private final Component teamName;

    @Nullable
    private final String vaultEraId;

    private final List<Era> eraTable;
    private final Container container;

    @Nullable
    private final TimeVaultViewContainer serverView;

    private final ContainerLevelAccess access;

    public TimeVaultMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(
                containerId,
                playerInventory,
                TimeVaultTier.byNumber(buf.readVarInt()),
                ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf),
                readEraId(buf),
                readEraTable(buf),
                null,
                ContainerLevelAccess.NULL);
    }

    public static TimeVaultMenu server(
            int containerId,
            Inventory playerInventory,
            MinecraftServer server,
            UUID teamId,
            TimeVaultFrequency frequency,
            TimeVaultTier tier,
            Component teamName,
            @Nullable String vaultEraId,
            ContainerLevelAccess access) {
        return new TimeVaultMenu(
                containerId,
                playerInventory,
                tier,
                teamName,
                vaultEraId,
                TimeVaultEras.all(),
                new TimeVaultViewContainer(server, teamId, frequency, tier.capacity(), vaultEraId),
                access);
    }

    public static void writeOpenPayload(
            RegistryFriendlyByteBuf buf, TimeVaultTier tier, Component teamName, @Nullable String vaultEraId) {
        buf.writeVarInt(tier.number());
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, teamName);
        buf.writeUtf(vaultEraId == null ? "" : vaultEraId);
        ERA_TABLE_STREAM_CODEC.encode(
                buf, TimeVaultEras.all().stream().map(EraSummary::of).toList());
    }

    @Nullable
    private static String readEraId(RegistryFriendlyByteBuf buf) {
        String id = buf.readUtf();
        return id.isEmpty() ? null : id;
    }

    private static List<Era> readEraTable(RegistryFriendlyByteBuf buf) {
        return ERA_TABLE_STREAM_CODEC.decode(buf).stream()
                .map(EraSummary::toEra)
                .toList();
    }

    private TimeVaultMenu(
            int containerId,
            Inventory playerInventory,
            TimeVaultTier tier,
            Component teamName,
            @Nullable String vaultEraId,
            List<Era> eraTable,
            @Nullable TimeVaultViewContainer serverView,
            ContainerLevelAccess access) {
        super(TimeVault.TIME_VAULT_MENU.get(), containerId);
        this.tier = tier;
        this.teamName = teamName;
        this.vaultEraId = vaultEraId;
        this.eraTable = eraTable;
        this.serverView = serverView;
        this.container = serverView != null ? serverView : new SimpleContainer(tier.capacity());
        this.access = access;

        int capacity = tier.capacity();
        int rows = vaultRows();
        for (int i = 0; i < capacity; i++) {
            addSlot(new VaultSlot(container, i, 0, 0));
        }
        applyScroll();

        int playerInvY = 103 + (rows - 4) * 18;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, playerInvY + row * 18));
            }
        }
        int hotbarY = 161 + (rows - 4) * 18;
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, hotbarY));
        }
    }

    public TimeVaultTier tier() {
        return tier;
    }

    public Component teamName() {
        return teamName;
    }

    public Optional<Era> vaultEra() {
        return eraTable.stream().filter(era -> era.id().equals(vaultEraId)).findFirst();
    }

    public boolean isUnanchored() {
        return vaultEra().isEmpty();
    }

    public String eraDisplayKey() {
        return vaultEra().map(Era::nameKey).orElse(TimeVaultEras.UNANCHORED_KEY);
    }

    public int eraColor() {
        return vaultEra().map(Era::color).orElse(UNANCHORED_COLOR);
    }

    private Optional<Era> eraOf(ItemStack stack) {
        Optional<Era> best = ItemEraResolver.bestTagged(eraTable, stack);
        if (best.isPresent()) {
            return best;
        }
        return ItemEraResolver.fallback(eraTable);
    }

    public boolean canAccept(ItemStack stack) {
        return VaultRules.accepts(stack, eraOf(stack).orElse(null), vaultEra().orElse(null));
    }

    public int totalRows() {
        return (tier.capacity() + 8) / 9;
    }

    public int vaultRows() {
        return Math.min(MAX_VISIBLE_ROWS, totalRows());
    }

    public boolean isScrollable() {
        return totalRows() > MAX_VISIBLE_ROWS;
    }

    public int maxScrollRow() {
        return Math.max(0, totalRows() - MAX_VISIBLE_ROWS);
    }

    public int scrollRow() {
        return scrollRow;
    }

    public void setScrollRow(int row) {
        int clamped = Math.max(0, Math.min(maxScrollRow(), row));
        if (clamped != scrollRow) {
            scrollRow = clamped;
            applyScroll();
        }
    }

    private void applyScroll() {
        int capacity = tier.capacity();
        for (int i = 0; i < capacity; i++) {
            int row = i / 9;
            int col = i % 9;
            int slotsInRow = Math.min(9, capacity - row * 9);
            int xOffset = ((9 - slotsInRow) * 18) / 2;
            int y = isRowVisible(row) ? 18 + (row - scrollRow) * 18 : HIDDEN_SLOT_Y;
            VaultSlot slot = new VaultSlot(container, i, 8 + col * 18 + xOffset, y);
            slot.index = i;
            slots.set(i, slot);
        }
    }

    public boolean isRowVisible(int row) {
        int visualRow = row - scrollRow;
        return visualRow >= 0 && visualRow < MAX_VISIBLE_ROWS;
    }

    public boolean isVaultSlot(Slot slot) {
        return slot instanceof VaultSlot;
    }

    public boolean isVaultSlotLocked(int index) {
        if (serverView != null) {
            return serverView.isLocked(index);
        }
        if (isUnanchored()) {
            return true;
        }
        return index >= 0 && index < tier.capacity() && container.getItem(index).is(TimeVault.TEMPORAL_ANOMALY.get());
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (clickType == ClickType.SWAP && (slotId < 0 || slotId >= slots.size())) {
            return;
        }
        if (clickType == ClickType.CLONE && slotId >= 0 && slotId < tier.capacity()) {
            return;
        }
        if (serverView != null) {
            serverView.pull();
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public void broadcastChanges() {
        if (serverView != null) {
            serverView.pull();
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int capacity = tier.capacity();
        if (index < capacity) {
            if (!moveItemStackTo(stack, capacity, capacity + PLAYER_INV_SLOTS, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!canAccept(stack) || !moveItemStackTo(stack, 0, capacity, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        if (serverView != null && !onViewTeam(player)) {
            return false;
        }
        return access.evaluate(
                (level, pos) -> level == player.level()
                        && level.isLoaded(pos)
                        && level.getBlockState(pos).getBlock() instanceof TimeVaultBlock vault
                        && vault.tier() == tier
                        && (serverView == null
                                || level.getBlockState(pos).getValue(TimeVaultBlock.FREQUENCY)
                                        == serverView.frequency())
                        && player.canInteractWithBlock(pos, 4.0),
                true);
    }

    private boolean onViewTeam(Player player) {
        return player instanceof ServerPlayer serverPlayer
                && TeamLookup.teamFor(serverPlayer)
                        .map(Team::getId)
                        .filter(serverView.teamId()::equals)
                        .isPresent();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (serverView != null) {
            serverView.push();
            access.execute((level, pos) -> TimeVaultBlock.playVaultSound(level, pos, TimeVaultSounds.CLOSE.get()));
        }
    }

    private class VaultSlot extends Slot {
        VaultSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPickup(Player player) {
            return !isVaultSlotLocked(getContainerSlot()) && !getItem().is(TimeVault.TEMPORAL_ANOMALY.get());
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !isVaultSlotLocked(getContainerSlot()) && canAccept(stack);
        }

        @Override
        public boolean isActive() {
            return isRowVisible(getContainerSlot() / 9);
        }
    }
}
