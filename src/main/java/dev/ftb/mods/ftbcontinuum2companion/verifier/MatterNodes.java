package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.util.Locale;
import net.minecraft.resources.ResourceLocation;

public final class MatterNodes {
    private MatterNodes() {}

    public static String name(String matter) {
        String trimmed = matter.trim().toLowerCase(Locale.ROOT);
        int colon = trimmed.indexOf(':');
        return colon < 0 ? trimmed : trimmed.substring(colon + 1);
    }

    public static Node of(String matter) {
        return Node.item(ResourceLocation.fromNamespaceAndPath("continuum2", "verifier/matter/" + name(matter)));
    }
}
