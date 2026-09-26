package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class DimensionMarker {
    public static final int MAX_TIER = 99;

    private final int tier;
    private final Supplier<? extends ItemLike> icon;
    private final Component name;
    private ItemStack stack;

    public DimensionMarker(int tier, Supplier<? extends ItemLike> icon, Component name) {
        if (tier < 0 || tier > MAX_TIER) {
            throw new IllegalArgumentException(
                    "Dimension marker tier must be between 0 and " + MAX_TIER + ", got " + tier);
        }
        this.tier = tier;
        this.icon = icon;
        this.name = name;
    }

    public int tier() {
        return tier;
    }

    public Component name() {
        return name;
    }

    public ItemStack icon() {
        if (stack == null) {
            ItemStack created = new ItemStack(icon.get());
            created.set(DataComponents.ITEM_NAME, name);
            stack = created;
        }
        return stack.copy();
    }
}
