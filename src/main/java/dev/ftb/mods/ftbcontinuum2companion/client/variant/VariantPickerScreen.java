package dev.ftb.mods.ftbcontinuum2companion.client.variant;

import dev.ftb.mods.ftbcontinuum2companion.variant.VariantPickerPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class VariantPickerScreen extends Screen {
    private static final int BUTTON_WIDTH = 200;
    private static final int BUTTON_HEIGHT = 20;
    private static final int ROW = 24;

    private final VariantPickerPayload payload;
    private int top;

    public VariantPickerScreen(VariantPickerPayload payload) {
        super(Component.translatable("continuum2.variant.picker.title"));
        this.payload = payload;
    }

    @Override
    protected void init() {
        top = height / 2 - payload.entries().size() * ROW / 2;
        int left = width / 2 - BUTTON_WIDTH / 2 + 12;
        for (int i = 0; i < payload.entries().size(); i++) {
            VariantPickerPayload.Entry entry = payload.entries().get(i);
            boolean affordable = payload.chronons() >= entry.cost();
            Button button = Button.builder(Component.translatable(entry.name()), b -> choose(entry))
                    .bounds(left, top + i * ROW, BUTTON_WIDTH, BUTTON_HEIGHT)
                    .tooltip(Tooltip.create(Component.translatable(
                            affordable ? "continuum2.variant.picker.cost" : "continuum2.variant.picker.cost_short",
                            entry.cost())))
                    .build();
            button.active = affordable;
            addRenderableWidget(button);
        }
    }

    private void choose(VariantPickerPayload.Entry entry) {
        if (minecraft != null && minecraft.player != null) {
            minecraft.player.connection.sendCommand("multidimcall " + entry.id());
        }
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top - 34, 0xFFFFFF);
        Component chronons = payload.chronons() == Integer.MAX_VALUE
                ? Component.translatable("continuum2.variant.picker.free")
                : Component.translatable("continuum2.variant.picker.chronons", payload.chronons());
        graphics.drawCenteredString(font, chronons, width / 2, top - 20, 0xA0A0A0);
        if (payload.entries().isEmpty()) {
            graphics.drawCenteredString(
                    font, Component.translatable("continuum2.variant.picker.none"), width / 2, height / 2, 0xA0A0A0);
            return;
        }
        int iconX = width / 2 - BUTTON_WIDTH / 2 - 12;
        for (int i = 0; i < payload.entries().size(); i++) {
            graphics.renderItem(payload.entries().get(i).icon(), iconX, top + i * ROW + 2);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
