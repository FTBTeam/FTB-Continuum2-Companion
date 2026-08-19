package dev.ftb.mods.ftbcontinuum2companion.compat.ae2;

import appeng.api.storage.StorageCells;

import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ContainerItems;

import net.minecraft.world.item.ItemStack;

public final class AeCellItems {
    private AeCellItems() {
    }

    public static void init() {
        ContainerItems.addTypeDetector(item -> StorageCells.isCellHandled(new ItemStack(item)));
    }
}
