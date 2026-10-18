package dev.ftb.mods.ftbcontinuum2companion.tori.client;

import advRocketry.space.GalaxySync;
import advRocketry.space.Planet;
import advRocketry.space.Star;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class ToriSolarSystem {
    private static final ResourceLocation SUN = legacy("env/sun");
    private static final ResourceLocation BLACK_HOLE = legacy("env/blackhole");
    private static final ResourceLocation ACCRETION_DISK = legacy("env/accretiondisk");
    private static final ResourceLocation RINGS = legacy("planets/rings");
    private static final ResourceLocation ATMOSPHERE = legacy("planets/atmosphere");
    private static final ResourceLocation EARTH = ResourceLocation.withDefaultNamespace("overworld");
    private static final double TIME_SCALE = 240;

    private ToriSolarSystem() {}

    private static ResourceLocation legacy(String path) {
        return ResourceLocation.fromNamespaceAndPath(
                "adv_rocketry", "textures/legacy/advancedrocketry/" + path + ".png");
    }

    static List<Star> stars() {
        return GalaxySync.clientStars().stream()
                .filter(star -> GalaxySync.clientPlanets().stream().anyMatch(planet -> planet.star == star.id()))
                .sorted(Comparator.comparingInt(Star::id))
                .toList();
    }

    @Nullable
    static Component draw(
            GuiGraphics graphics,
            int x,
            int y,
            int width,
            int height,
            int starIndex,
            float ticks,
            boolean targeted,
            boolean striking,
            int mouseX,
            int mouseY) {
        List<Star> stars = stars();
        if (stars.isEmpty()) {
            return null;
        }
        Star star = stars.get(Math.floorMod(starIndex, stars.size()));
        double time = ticks * TIME_SCALE;
        float cx = x + width / 2f;
        float cy = y + height / 2f + 4;
        float maxRadius = Math.min(width, height) / 2f - 8;

        List<Planet> bodies = GalaxySync.clientPlanets().stream()
                .filter(planet -> planet.star == star.id() && planet.parent < 0 && planet.id >= 0)
                .sorted(Comparator.comparingInt(planet -> planet.orbitalDistance))
                .toList();
        double minDistance = bodies.stream()
                .mapToDouble(p -> Math.sqrt(p.orbitalDistance))
                .min()
                .orElse(1);
        double maxDistance = bodies.stream()
                .mapToDouble(p -> Math.sqrt(p.orbitalDistance))
                .max()
                .orElse(1);

        Component hovered = null;
        drawStar(graphics, star, cx, cy, ticks);
        if (inside(mouseX, mouseY, cx, cy, 8)) {
            hovered = Component.literal(star.name());
        }
        for (Planet planet : bodies) {
            float radius = orbit(planet, minDistance, maxDistance, maxRadius);
            drawOrbit(graphics, cx, cy, radius, 0x40FFFFFF);
            double angle = planet.orbitalAngle(time, star, null);
            float px = cx + (float) Math.cos(angle) * radius;
            float py = cy + (float) Math.sin(angle) * radius * 0.6f;
            float size = planet.gasGiant ? 7 : 4.5f;
            boolean earth = EARTH.equals(planet.dimension);
            if (earth && targeted) {
                float pulse = 1 + 0.25f * Mth.sin(ticks * 0.3f);
                drawOrbit(graphics, px, py, size * 1.8f * pulse, striking ? 0xC0FF7A2E : 0xC04EE6FF);
            }
            drawPlanet(graphics, planet, px, py, size);
            if (inside(mouseX, mouseY, px, py, size + 1)) {
                hovered = Component.literal(planet.name);
            }
            for (Planet moon : GalaxySync.clientPlanets()) {
                if (moon.parent != planet.id) {
                    continue;
                }
                float moonRadius = size + 4 + Math.min(6, moon.orbitalDistance / 40f);
                double moonAngle = moon.orbitalAngle(time, star, planet);
                float mx = px + (float) Math.cos(moonAngle) * moonRadius;
                float my = py + (float) Math.sin(moonAngle) * moonRadius * 0.6f;
                drawPlanet(graphics, moon, mx, my, 2.5f);
                if (inside(mouseX, mouseY, mx, my, 3)) {
                    hovered = Component.literal(moon.name);
                }
            }
            if (earth && striking) {
                drawStreak(graphics, x + width - 4, y + 4, px, py, ticks);
            }
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        graphics.drawCenteredString(
                net.minecraft.client.Minecraft.getInstance().font, star.name(), x + width / 2, y + 3, 0xFF8FE8FF);
        return hovered;
    }

    private static float orbit(Planet planet, double min, double max, float maxRadius) {
        double span = Math.max(0.001, max - min);
        double fraction = (Math.sqrt(planet.orbitalDistance) - min) / span;
        return (float) (14 + fraction * (maxRadius - 14));
    }

    private static boolean inside(int mouseX, int mouseY, float x, float y, float radius) {
        return (mouseX - x) * (mouseX - x) + (mouseY - y) * (mouseY - y) <= radius * radius;
    }

    private static void drawOrbit(GuiGraphics graphics, float cx, float cy, float radius, int color) {
        int segments = Math.max(24, (int) (radius * 2));
        for (int i = 0; i < segments; i += 2) {
            double angle = i * Math.PI * 2 / segments;
            int px = Math.round(cx + (float) Math.cos(angle) * radius);
            int py = Math.round(cy + (float) Math.sin(angle) * radius * 0.6f);
            graphics.fill(px, py, px + 1, py + 1, color);
        }
    }

    private static void drawStreak(GuiGraphics graphics, float fromX, float fromY, float toX, float toY, float ticks) {
        float phase = (ticks * 0.05f) % 1f;
        for (int i = 0; i < 24; i++) {
            float t = (i / 24f + phase) % 1f;
            int px = Math.round(Mth.lerp(t, fromX, toX));
            int py = Math.round(Mth.lerp(t, fromY, toY));
            int alpha = (int) (t * 220) << 24;
            graphics.fill(px, py, px + 2, py + 2, alpha | 0xFF9A3C);
        }
    }

    private static void drawPlanet(GuiGraphics graphics, Planet planet, float x, float y, float radius) {
        int size = Math.max(2, Math.round(radius * 2));
        int left = Math.round(x - size / 2f);
        int top = Math.round(y - size / 2f);
        RenderSystem.enableBlend();
        if (planet.rings) {
            tint(planet.ringColor, 0.9f);
            int ring = Math.round(size * 1.8f);
            blit(graphics, RINGS, Math.round(x - ring / 2f), Math.round(y - ring / 2f), ring);
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        blit(graphics, planet.icon(), left, top, size);
        if (!planet.gasGiant && planet.atmosphere > 25) {
            tint(planet.skyColor, 0.45f);
            blit(graphics, ATMOSPHERE, left, top, size);
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static void drawStar(GuiGraphics graphics, Star star, float cx, float cy, float ticks) {
        RenderSystem.enableBlend();
        if (star.blackHole()) {
            graphics.pose().pushPose();
            graphics.pose().translate(cx, cy, 0);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(ticks * 2));
            RenderSystem.setShaderColor(1, 0.55f, 0.4f, 1);
            blit(graphics, ACCRETION_DISK, -14, -14, 28);
            graphics.pose().popPose();
            RenderSystem.setShaderColor(1, 0.5f, 0.4f, 1);
            blit(graphics, BLACK_HOLE, Math.round(cx - 6), Math.round(cy - 6), 12);
        } else {
            float[] color = Star.color(star.temperature());
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.setShaderColor(color[0], color[1], color[2], 1);
            int glow = Math.round(18 + 2 * Mth.sin(ticks * 0.1f));
            blit(graphics, SUN, Math.round(cx - glow / 2f), Math.round(cy - glow / 2f), glow);
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static void tint(int color, float alpha) {
        RenderSystem.setShaderColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, alpha);
    }

    private static void blit(GuiGraphics graphics, ResourceLocation texture, int x, int y, int size) {
        graphics.blit(texture, x, y, size, size, 0, 0, 1, 1, 1, 1);
    }
}
