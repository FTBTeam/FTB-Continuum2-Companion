package dev.ftb.mods.ftbcontinuum2companion.client.gui;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVaultTier;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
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
            TEXTURES.put(
                    tier,
                    ResourceLocation.fromNamespaceAndPath(
                            CompanionRegistries.NAMESPACE, "textures/gui/time_vault_" + tier.number() + ".png"));
        }
    }

    private static final int TITLE_COLOR = 0xE6EAEE;
    private static final int ACCENT_COLOR = Era.DEFAULT_COLOR;
    private static final int LABEL_COLOR = TimeVaultMenu.UNANCHORED_COLOR;

    private static final int TRACK_COLOR = 0xFF121316;
    private static final int TRACK_EDGE_COLOR = 0xFF34373C;
    private static final int THUMB_COLOR = 0xFF3EE6DC;
    private static final int THUMB_EDGE_COLOR = 0xFF0F4F4C;

    private static final String ELLIPSIS = "...";
    private static final int GUTTER = 6;

    private static final int SCROLL_X = 169;
    private static final int SCROLL_W = 6;
    private static final int SCROLL_Y = 17;
    private static final int MIN_THUMB_H = 12;

    private boolean draggingThumb;

    public TimeVaultScreen(TimeVaultMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = 114 + menu.vaultRows() * 18;
        this.inventoryLabelY = this.imageHeight - 92;
        this.titleLabelY = 4;
    }

    private int trackHeight() {
        return TimeVaultMenu.MAX_VISIBLE_ROWS * 18;
    }

    private int thumbHeight() {
        int visible = TimeVaultMenu.MAX_VISIBLE_ROWS;
        int total = menu.totalRows();
        return Math.max(MIN_THUMB_H, trackHeight() * visible / Math.max(1, total));
    }

    private int thumbY() {
        int max = menu.maxScrollRow();
        if (max <= 0) {
            return 0;
        }
        return (trackHeight() - thumbHeight()) * menu.scrollRow() / max;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(
                TEXTURES.get(menu.tier()), leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
        if (menu.isScrollable()) {
            renderScrollbar(graphics);
        }
    }

    private void renderScrollbar(GuiGraphics graphics) {
        int x = leftPos + SCROLL_X;
        int y = topPos + SCROLL_Y;
        int h = trackHeight();
        graphics.fill(x, y, x + SCROLL_W, y + h, TRACK_COLOR);
        graphics.fill(x, y, x + 1, y + h, TRACK_EDGE_COLOR);
        graphics.fill(x + SCROLL_W - 1, y, x + SCROLL_W, y + h, TRACK_EDGE_COLOR);

        int th = thumbHeight();
        int ty = y + thumbY();
        graphics.fill(x + 1, ty, x + SCROLL_W - 1, ty + th, THUMB_COLOR);
        graphics.fill(x + 1, ty + th - 1, x + SCROLL_W - 1, ty + th, THUMB_EDGE_COLOR);
    }

    private boolean overScrollbar(double mouseX, double mouseY) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        return x >= SCROLL_X && x < SCROLL_X + SCROLL_W && y >= SCROLL_Y && y < SCROLL_Y + trackHeight();
    }

    private void scrollToMouse(double mouseY) {
        int max = menu.maxScrollRow();
        if (max <= 0) {
            return;
        }
        int th = thumbHeight();
        double travel = Math.max(1, trackHeight() - th);
        double local = mouseY - topPos - SCROLL_Y - th / 2.0;
        menu.setScrollRow((int) Math.round(local / travel * max));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (menu.isScrollable() && scrollY != 0) {
            menu.setScrollRow(menu.scrollRow() - (int) Math.signum(scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (menu.isScrollable() && button == 0 && overScrollbar(mouseX, mouseY)) {
            draggingThumb = true;
            scrollToMouse(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingThumb) {
            scrollToMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingThumb = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TITLE_COLOR, false);
        String team = fitRight(menu.teamName().getString(), titleLabelX + font.width(title));
        graphics.drawString(font, team, imageWidth - 8 - font.width(team), titleLabelY, ACCENT_COLOR, false);

        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LABEL_COLOR, false);
        String era = fitRight(
                Component.translatable(menu.eraDisplayKey()).getString(),
                inventoryLabelX + font.width(playerInventoryTitle));
        int eraColor = menu.isUnanchored() ? LABEL_COLOR : menu.eraColor();
        graphics.drawString(font, era, imageWidth - 8 - font.width(era), inventoryLabelY, eraColor, false);
    }

    private String fitRight(String text, int leftLabelEnd) {
        int available = imageWidth - 8 - leftLabelEnd - GUTTER;
        if (available <= 0) {
            return "";
        }
        if (font.width(text) <= available) {
            return text;
        }
        int ellipsis = font.width(ELLIPSIS);
        return font.plainSubstrByWidth(text, Math.max(0, available - ellipsis)) + ELLIPSIS;
    }
}
