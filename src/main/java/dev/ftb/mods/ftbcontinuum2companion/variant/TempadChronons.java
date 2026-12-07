package dev.ftb.mods.ftbcontinuum2companion.variant;

import dev.ftb.mods.ftbcontinuum2companion.compat.curios.CuriosStacks;
import earth.terrarium.tempad.api.ActionType;
import earth.terrarium.tempad.api.tva_device.ChrononHandler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

final class TempadChronons {
    private static final boolean CURIOS = ModList.get().isLoaded("curios");

    private TempadChronons() {}

    static int available(ServerPlayer player) {
        long total = 0;
        for (ChrononHandler handler : handlers(player)) {
            total += handler.getPower();
        }
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    static boolean draw(ServerPlayer player, int cost) {
        if (cost <= 0) {
            return true;
        }
        List<ChrononHandler> handlers = handlers(player);
        long total = 0;
        for (ChrononHandler handler : handlers) {
            total += handler.extract(cost, ActionType.Simulate);
        }
        if (total < cost) {
            return false;
        }
        int remaining = cost;
        for (ChrononHandler handler : handlers) {
            if (remaining <= 0) {
                break;
            }
            remaining -= handler.extract(remaining, ActionType.Execute);
        }
        return remaining <= 0;
    }

    static void refund(ServerPlayer player, int amount) {
        int remaining = amount;
        for (ItemStack stack : stacks(player)) {
            if (remaining <= 0) {
                return;
            }
            if (stack.isEmpty()) {
                continue;
            }
            ChrononHandler handler = ChrononHandler.Capabilities.getItem().getCapability(stack, null);
            if (handler != null && handler.getCanInsert()) {
                remaining -= handler.insert(remaining, ActionType.Execute);
            }
        }
    }

    private static List<ItemStack> stacks(ServerPlayer player) {
        List<ItemStack> stacks = new ArrayList<>(player.getInventory().items);
        stacks.addAll(player.getInventory().offhand);
        if (CURIOS) {
            stacks.addAll(CuriosStacks.equipped(player));
        }
        return stacks;
    }

    private static List<ChrononHandler> handlers(ServerPlayer player) {
        List<ChrononHandler> handlers = new ArrayList<>();
        for (ItemStack stack : stacks(player)) {
            if (stack.isEmpty()) {
                continue;
            }
            ChrononHandler handler = ChrononHandler.Capabilities.getItem().getCapability(stack, null);
            if (handler != null && handler.getCanExtract() && handler.getPower() > 0) {
                handlers.add(handler);
            }
        }
        return handlers;
    }
}
