package dev.ftb.mods.ftbcontinuum2companion.verifier;

import net.minecraft.resources.ResourceLocation;

public final class DataModelNodes {
    public static final ResourceLocation ITEM = ResourceLocation.parse("hostilenetworks:data_model");

    private static final String PREFIX = "verifier/data_model/";

    private DataModelNodes() {}

    public static Node of(ResourceLocation model) {
        return Node.item(ResourceLocation.fromNamespaceAndPath(
                "continuum2", PREFIX + model.getNamespace() + "/" + model.getPath()));
    }

    public static boolean is(Node node) {
        return node.kind() == Node.Kind.ITEM
                && node.id().getNamespace().equals("continuum2")
                && node.id().getPath().startsWith(PREFIX);
    }

    public static ResourceLocation vaultItem(Node node) {
        return is(node) ? ITEM : node.id();
    }
}
