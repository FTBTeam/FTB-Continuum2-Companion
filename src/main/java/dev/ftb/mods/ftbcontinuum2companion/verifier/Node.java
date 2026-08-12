package dev.ftb.mods.ftbcontinuum2companion.verifier;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

public record Node(boolean fluid, ResourceLocation id) implements Comparable<Node> {
    public static Node of(Item item) {
        return new Node(false, BuiltInRegistries.ITEM.getKey(item));
    }

    public static Node of(ItemStack stack) {
        return of(stack.getItem());
    }

    public static Node of(Fluid fluidValue) {
        return new Node(true, BuiltInRegistries.FLUID.getKey(fluidValue));
    }

    public static Node item(ResourceLocation id) {
        return new Node(false, id);
    }

    public static Node fluid(ResourceLocation id) {
        return new Node(true, id);
    }

    @Override
    public int compareTo(Node other) {
        if (fluid != other.fluid) {
            return fluid ? 1 : -1;
        }
        return id.compareTo(other.id);
    }

    @Override
    public String toString() {
        return (fluid ? "fluid:" : "") + id;
    }
}
