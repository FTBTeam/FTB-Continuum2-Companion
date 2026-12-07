package dev.ftb.mods.ftbcontinuum2companion.tori.client;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.tori.MeteorRecipe;
import dev.ftb.mods.ftbcontinuum2companion.tori.MeteorTarget;
import dev.ftb.mods.ftbcontinuum2companion.tori.Tori;
import dev.ftb.mods.ftbcontinuum2companion.tori.ToriMenu;
import dev.ftb.mods.ftbcontinuum2companion.tori.ToriStatus;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.ModList;

public class ToriScreen extends AbstractContainerScreen<ToriMenu> {
    private static final boolean ADV_ROCKETRY = ModList.get().isLoaded("adv_rocketry");
    private static final int PANEL_X = 8;
    private static final int PANEL_Y = 16;
    private static final int PANEL_W = 132;
    private static final int PANEL_H = 92;
    private static final int LIST_X = 146;
    private static final int LIST_Y = 16;
    private static final int LIST_W = 102;
    private static final int ROW_H = 14;
    private static final int ROWS = 3;
    private static final int FRAME = 0xFF0B1620;
    private static final int EDGE = 0xFF2E6F8E;
    private static final int GLOW = 0xFF4EE6FF;
    private static final int TEXT = 0xFFCBEFFF;
    private static final int DIM = 0xFF6F95A8;

    private Button action;
    private int scroll;
    private int starIndex;

    public ToriScreen(ToriMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = ToriMenu.WIDTH;
        imageHeight = ToriMenu.HEIGHT;
        inventoryLabelY = imageHeight + 1000;
    }

    @Override
    protected void init() {
        super.init();
        action = addRenderableWidget(Button.builder(Component.empty(), button -> pressAction())
                .bounds(leftPos + LIST_X, topPos + 110, LIST_W, 16)
                .build());
        addRenderableWidget(Button.builder(Component.literal("<"), button -> starIndex--)
                .bounds(leftPos + PANEL_X + 2, topPos + PANEL_Y + PANEL_H - 12, 10, 10)
                .build());
        addRenderableWidget(Button.builder(Component.literal(">"), button -> starIndex++)
                .bounds(leftPos + PANEL_X + PANEL_W - 12, topPos + PANEL_Y + PANEL_H - 12, 10, 10)
                .build());
    }

    private List<RecipeHolder<MeteorRecipe>> meteors() {
        return minecraft == null || minecraft.level == null
                ? List.of()
                : Tori.meteors(minecraft.level.getRecipeManager());
    }

    @Nullable
    private MeteorRecipe selected() {
        List<RecipeHolder<MeteorRecipe>> meteors = meteors();
        int index = menu.selectedIndex();
        return index >= 0 && index < meteors.size() ? meteors.get(index).value() : null;
    }

    private void pressAction() {
        int id = menu.status().needsAcknowledge() ? ToriMenu.BUTTON_ACKNOWLEDGE : ToriMenu.BUTTON_REDIRECT;
        click(id);
    }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        ToriStatus status = menu.status();
        action.setMessage(
                status.needsAcknowledge()
                        ? Component.translatable("continuum2.tori.acknowledge")
                        : Component.translatable("continuum2.tori.redirect"));
        action.active = !status.busy() && (status.needsAcknowledge() || selected() != null);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        List<RecipeHolder<MeteorRecipe>> meteors = meteors();
        for (int row = 0; row < ROWS; row++) {
            int index = scroll + row;
            if (index >= meteors.size()) {
                break;
            }
            int rx = leftPos + LIST_X;
            int ry = topPos + LIST_Y + row * ROW_H;
            if (mouseX >= rx && mouseX < rx + LIST_W && mouseY >= ry && mouseY < ry + ROW_H) {
                if (!menu.status().busy()) {
                    click(ToriMenu.BUTTON_SELECT + index);
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = Math.max(0, meteors().size() - ROWS);
        scroll = Math.clamp(scroll - (int) Math.signum(scrollY), 0, max);
        return true;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        frame(graphics, x, y, imageWidth, imageHeight, 0xFF101C26);
        frame(graphics, x + PANEL_X - 1, y + PANEL_Y - 1, PANEL_W + 2, PANEL_H + 2, 0xFF02060A);
        frame(graphics, x + LIST_X - 1, y + LIST_Y - 1, LIST_W + 2, ROWS * ROW_H + 2, FRAME);
        slotFrame(graphics, x + ToriMenu.CHIP_X - 1, y + ToriMenu.CHIP_Y - 1);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                slotFrame(graphics, x + 47 + column * 18, y + 139 + row * 18);
            }
        }
        for (int column = 0; column < 9; column++) {
            slotFrame(graphics, x + 47 + column * 18, y + 197);
        }
    }

    private static void frame(GuiGraphics graphics, int x, int y, int width, int height, int fill) {
        graphics.fill(x, y, x + width, y + height, EDGE);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, fill);
    }

    private static void slotFrame(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF1E3A4A);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF05090D);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Component hovered = null;
        if (ADV_ROCKETRY && minecraft != null && minecraft.level != null) {
            graphics.enableScissor(
                    leftPos + PANEL_X, topPos + PANEL_Y, leftPos + PANEL_X + PANEL_W, topPos + PANEL_Y + PANEL_H);
            hovered = ToriSolarSystem.draw(
                    graphics,
                    leftPos + PANEL_X,
                    topPos + PANEL_Y,
                    PANEL_W,
                    PANEL_H,
                    starIndex,
                    minecraft.level.getGameTime() + partialTick,
                    menu.chip().has(Tori.METEOR_TARGET.get()),
                    menu.status().busy(),
                    mouseX,
                    mouseY);
            graphics.disableScissor();
        }
        drawList(graphics, mouseX, mouseY);
        drawDetails(graphics);
        drawBars(graphics, mouseX, mouseY);
        if (hovered != null) {
            graphics.renderTooltip(font, hovered, mouseX, mouseY);
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void drawList(GuiGraphics graphics, int mouseX, int mouseY) {
        List<RecipeHolder<MeteorRecipe>> meteors = meteors();
        for (int row = 0; row < ROWS; row++) {
            int index = scroll + row;
            if (index >= meteors.size()) {
                break;
            }
            MeteorRecipe recipe = meteors.get(index).value();
            int rx = leftPos + LIST_X;
            int ry = topPos + LIST_Y + row * ROW_H;
            boolean chosen = index == menu.selectedIndex();
            boolean hover = mouseX >= rx && mouseX < rx + LIST_W && mouseY >= ry && mouseY < ry + ROW_H;
            if (chosen || hover) {
                graphics.fill(rx, ry, rx + LIST_W, ry + ROW_H, chosen ? 0xFF1F4F66 : 0xFF14303F);
            }
            graphics.pose().pushPose();
            graphics.pose().translate(rx + 1, ry + 1, 0);
            graphics.pose().scale(0.75F, 0.75F, 1);
            graphics.renderItem(recipe.icon(), 0, 0);
            graphics.pose().popPose();
            graphics.drawString(font, recipe.name(), rx + 15, ry + 3, chosen ? GLOW : TEXT, false);
            if (hover) {
                graphics.renderComponentTooltip(font, composition(recipe), mouseX, mouseY);
            }
        }
    }

    private static List<Component> composition(MeteorRecipe recipe) {
        List<Component> lines = new ArrayList<>();
        lines.add(recipe.name().copy().withStyle(ChatFormatting.AQUA));
        int total = recipe.totalWeight();
        for (MeteorRecipe.Part part : recipe.composition()) {
            lines.add(Component.translatable(
                            "continuum2.tori.part",
                            String.format("%.1f", part.weight() * 100.0 / total),
                            part.block().getName())
                    .withStyle(ChatFormatting.GRAY));
        }
        recipe.core()
                .ifPresent(core -> lines.add(Component.translatable("continuum2.tori.core", core.getName())
                        .withStyle(ChatFormatting.GRAY)));
        return lines;
    }

    private void drawDetails(GuiGraphics graphics) {
        int x = leftPos + LIST_X;
        int y = topPos + 60;
        MeteorRecipe recipe = selected();
        if (recipe != null) {
            small(
                    graphics,
                    Component.translatable("continuum2.tori.cost", Tori.tierName(recipe.eu()), recipe.eu()),
                    x,
                    y,
                    Tori.accepts(recipe.eu()) ? TEXT : 0xFFFF6B6B);
            small(graphics, Component.translatable("continuum2.tori.chronons", recipe.chronons()), x, y + 7, TEXT);
            small(
                    graphics,
                    Component.translatable("continuum2.tori.time", String.format("%.1f", recipe.duration() / 20.0)),
                    x,
                    y + 14,
                    TEXT);
        } else {
            small(graphics, Component.translatable("continuum2.tori.pick"), x, y, DIM);
        }
        MeteorTarget target = menu.chip().get(Tori.METEOR_TARGET.get());
        int tx = leftPos + ToriMenu.CHIP_X + 20;
        int ty = topPos + ToriMenu.CHIP_Y + 1;
        if (target == null) {
            small(
                    graphics,
                    Component.translatable(
                            menu.chip().isEmpty() ? "continuum2.tori.insert_chip" : "continuum2.tori.chip_blank"),
                    tx,
                    ty,
                    DIM);
        } else {
            small(graphics, Component.literal(target.pos().toShortString()), tx, ty, GLOW);
            small(graphics, Component.literal(target.dimension().location().getPath()), tx, ty + 7, DIM);
        }
    }

    private void drawBars(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = leftPos + PANEL_X;
        int width = PANEL_W;
        long euCapacity = CompanionConfig.toriEuBuffer();
        int chrononCapacity = CompanionConfig.toriChrononBuffer();
        bar(graphics, x, topPos + 112, width, (float) menu.euStored() / euCapacity, 0xFFE8C547);
        bar(graphics, x, topPos + 119, width, (float) menu.chronons() / chrononCapacity, 0xFFB16CFF);
        MeteorRecipe recipe = selected();
        float progress = menu.status() == ToriStatus.PROCESSING && recipe != null
                ? (float) menu.progress() / recipe.duration()
                : menu.status() == ToriStatus.IN_FLIGHT || menu.status() == ToriStatus.COMPLETE ? 1 : 0;
        bar(graphics, leftPos + LIST_X, topPos + 104, LIST_W, progress, GLOW);
        Component status = menu.status() == ToriStatus.IDLE && !menu.linked()
                ? ToriStatus.NO_METRONOME.label()
                : menu.status().label();
        if (menu.status() == ToriStatus.NO_METRONOME || (menu.status() == ToriStatus.IDLE && !menu.linked())) {
            status = Component.translatable(
                            "continuum2.tori.status.no_metronome_radius", CompanionConfig.toriLinkRadius())
                    .withStyle(ChatFormatting.RED);
        }
        graphics.drawString(font, status, leftPos + PANEL_X, topPos + 127, 0xFFFFFFFF, false);
        if (mouseY >= topPos + 111 && mouseY < topPos + 117 && mouseX >= x && mouseX < x + width) {
            graphics.renderTooltip(
                    font, Component.translatable("continuum2.tori.eu", menu.euStored(), euCapacity), mouseX, mouseY);
        } else if (mouseY >= topPos + 118 && mouseY < topPos + 124 && mouseX >= x && mouseX < x + width) {
            graphics.renderTooltip(
                    font,
                    Component.translatable("continuum2.tori.chronon_bar", menu.chronons(), chrononCapacity),
                    mouseX,
                    mouseY);
        }
    }

    private static void bar(GuiGraphics graphics, int x, int y, int width, float fraction, int color) {
        graphics.fill(x, y, x + width, y + 5, 0xFF1E3A4A);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 4, 0xFF05090D);
        int filled = Math.round((width - 2) * Math.clamp(fraction, 0, 1));
        if (filled > 0) {
            graphics.fill(x + 1, y + 1, x + 1 + filled, y + 4, color);
        }
    }

    private void small(GuiGraphics graphics, Component text, int x, int y, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(0.7F, 0.7F, 1);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, GLOW, false);
    }
}
