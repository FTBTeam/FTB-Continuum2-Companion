package dev.ftb.mods.ftbcontinuum2companion.client.gui;

import dev.ftb.mods.ftbcontinuum2companion.admin.AdminSuperCoilMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class AdminSuperCoilScreen extends AbstractContainerScreen<AdminSuperCoilMenu> {
    private EditBox rateBox;

    public AdminSuperCoilScreen(AdminSuperCoilMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 72;
    }

    @Override
    protected void init() {
        super.init();
        rateBox = new EditBox(font, leftPos + 12, topPos + 34, 104, 18,
            Component.translatable("continuum2.admin_super_coil.rate"));
        rateBox.setMaxLength(10);
        rateBox.setFilter(text -> text.chars().allMatch(Character::isDigit));
        rateBox.setValue(String.valueOf(menu.getRate()));
        addRenderableWidget(rateBox);
        addRenderableWidget(Button.builder(Component.translatable("continuum2.admin_super_coil.set"), button -> apply())
            .bounds(leftPos + 122, topPos + 34, 42, 18)
            .build());
        setInitialFocus(rateBox);
    }

    private void apply() {
        long parsed;
        try {
            parsed = Long.parseLong(rateBox.getValue());
        } catch (NumberFormatException e) {
            return;
        }
        int rate = (int) Math.min(Integer.MAX_VALUE, Math.max(1L, parsed));
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, rate);
        }
        onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            apply();
            return true;
        }
        if (rateBox.keyPressed(keyCode, scanCode, modifiers) || rateBox.canConsumeInput()) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.fill(leftPos - 1, topPos - 1, leftPos + imageWidth + 1, topPos + imageHeight + 1, 0xFF000000);
        guiGraphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF2B2B3F);
        guiGraphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFF17171F);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, 8, 0xC8A2F8, false);
        guiGraphics.drawString(font, Component.translatable("continuum2.admin_super_coil.rate"), titleLabelX, 22, 0xA0A0A0, false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
    }
}
