package dev.ftb.mods.ftbcontinuum2companion.verifier;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

public record Node(Kind kind, ResourceLocation id) implements Comparable<Node> {
    public enum Kind {
        ITEM(""),
        FLUID("fluid:"),
        CHEMICAL("chemical:"),
        BACTERIA("bacteria:"),
        PARTICLE("particle:");

        private final String prefix;

        Kind(String prefix) {
            this.prefix = prefix;
        }

        public String prefix() {
            return prefix;
        }
    }

    public static Node of(Item item) {
        return new Node(Kind.ITEM, BuiltInRegistries.ITEM.getKey(item));
    }

    public static Node of(ItemStack stack) {
        return of(stack.getItem());
    }

    public static Node of(Fluid fluidValue) {
        return new Node(Kind.FLUID, BuiltInRegistries.FLUID.getKey(fluidValue));
    }

    public static Node item(ResourceLocation id) {
        return new Node(Kind.ITEM, id);
    }

    public static Node fluid(ResourceLocation id) {
        return new Node(Kind.FLUID, id);
    }

    public static Node chemical(ResourceLocation id) {
        return new Node(Kind.CHEMICAL, id);
    }

    public static Node bacteria(ResourceLocation id) {
        return new Node(Kind.BACTERIA, id);
    }

    public static Node particle(ResourceLocation id) {
        return new Node(Kind.PARTICLE, id);
    }

    public boolean fluid() {
        return kind == Kind.FLUID;
    }

    @Override
    public int compareTo(Node other) {
        if (kind != other.kind) {
            return kind.compareTo(other.kind);
        }
        return id.compareTo(other.id);
    }

    @Override
    public String toString() {
        return kind.prefix() + id;
    }
}
