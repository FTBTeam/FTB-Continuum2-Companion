package dev.ftb.mods.ftbcontinuum2companion.client.variant;

import dev.ftb.mods.ftbcontinuum2companion.variant.VariantPickerPayload;
import net.minecraft.client.Minecraft;

public final class VariantClientHooks {
    private VariantClientHooks() {}

    public static void openPicker(VariantPickerPayload payload) {
        Minecraft.getInstance().setScreen(new VariantPickerScreen(payload));
    }
}
