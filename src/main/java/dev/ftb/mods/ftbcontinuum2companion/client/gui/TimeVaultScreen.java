package dev.ftb.mods.ftbcontinuum2companion.client.gui;

import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVaultTier;
import dev.ftb.mods.ftbcontinuum2companion.timevault.menu.TimeVaultMenu;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class TimeVaultScreen extends AbstractContainerScreen<TimeVaultMenu> {
    private static final Map<TimeVaultTier, ResourceLocation> TEXTURES = new EnumMap<>(TimeVaultTier.class);

    static {
        for (TimeVaultTier tier : TimeVaultTier.values()) {
            TEXTURES.put(tier, ResourceLocation.fromNamespaceAndPath("continuum2",
                "textures/gui/time_vault_" + tier.number() + ".png"));
        }
    }

    private static final int TITLE_COLOR = 0xE6EAEE;
    private static final int ACCENT_COLOR = 0x48D6D6;
    private static final int LABEL_COLOR = 0x9AA0A6;

    public TimeVaultScreen(TimeVaultMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = 114 + menu.vaultRows() * 18;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURES.get(menu.tier()), leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TITLE_COLOR, false);
        Component team = menu.teamName();
        graphics.drawString(font, team, imageWidth - 8 - font.width(team), titleLabelY, ACCENT_COLOR, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LABEL_COLOR, false);
        Component era = Component.translatable(menu.eraDisplayKey());
        int eraColor = menu.isUnanchored() ? LABEL_COLOR : menu.eraColor();
        graphics.drawString(font, era, imageWidth - 8 - font.width(era), inventoryLabelY, eraColor, false);
    }
}
