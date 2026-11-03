package dev.ftb.mods.ftbcontinuum2companion.firepit;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import snownee.jade.api.ui.Element;

final class FlameProgressElement extends Element {
    private static final ResourceLocation FLAME =
            ResourceLocation.fromNamespaceAndPath("continuum2", "textures/gui/firepit_flame.png");
    private static final ResourceLocation SHADOW =
            ResourceLocation.fromNamespaceAndPath("continuum2", "textures/gui/firepit_flame_shadow.png");
    private static final int SIZE = 14;
    private final float remaining;

    FlameProgressElement(float remaining) {
        this.remaining = Mth.clamp(remaining, 0.0F, 1.0F);
    }

    @Override
    public Vec2 getSize() {
        return new Vec2(SIZE + 2, SIZE + 2);
    }

    @Override
    public void render(GuiGraphics graphics, float x, float y, float maxX, float maxY) {
        int left = Math.round(x) + 1;
        int top = Math.round(y) + 1;
        int lit = remaining <= 0.0F ? 0 : Mth.ceil(remaining * (SIZE - 1)) + 1;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(SHADOW, left, top, 0, 0, SIZE, SIZE, SIZE, SIZE);
        if (lit <= 0) return;
        graphics.blit(FLAME, left, top + SIZE - lit, 0, SIZE - lit, SIZE, lit, SIZE, SIZE);
    }
}
