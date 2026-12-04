package com.aether.aethervisuals.util.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;

public class Render2D {

    public static class ThemePreset {
        public final String name;
        public final int primary;
        public final int secondary;

        public ThemePreset(String name, int primary, int secondary) {
            this.name = name;
            this.primary = primary;
            this.secondary = secondary;
        }
    }

    public static final ThemePreset[] SPRING_THEMES = new ThemePreset[] {
        new ThemePreset("Mono",    0xFFFFFFFF, 0xFFA0A0A8), // Чёрно-белый строгий
        new ThemePreset("Sakura",  0xFFFFB7C5, 0xFFF472B6), // Весенняя сакура
        new ThemePreset("Mint",    0xFF6EE7B7, 0xFF34D399), // Свежая мята
        new ThemePreset("Lavender",0xFFC4B5FD, 0xFFA78BFA), // Мягкая лаванда
        new ThemePreset("Sky",     0xFF7DD3FC, 0xFF38BDF8), // Весеннее небо
        new ThemePreset("Peach",   0xFFFDBA74, 0xFFFB923C)  // Тёплый персик
    };

    public static int currentThemeIndex = 0;

    // Динамические цвета, которые автоматически перекрашивают весь клиент
    public static int ACCENT_PURPLE = SPRING_THEMES[0].primary;
    public static int ACCENT_CYAN   = SPRING_THEMES[0].secondary;

    public static final int GLASS_BG   = 0xAA0C0C0E;
    public static final int MATTE_BG   = 0xCC0E0E11;
    public static final int MATTE_CARD = 0xB8151519;

    public static void setTheme(int index) {
        if (index < 0 || index >= SPRING_THEMES.length) return;
        currentThemeIndex = index;
        ACCENT_PURPLE = SPRING_THEMES[index].primary;
        ACCENT_CYAN   = SPRING_THEMES[index].secondary;
    }

    public static void drawStrictText(DrawContext context, TextRenderer tr, String text, float x, float y, int color) {
        context.drawText(tr, text, Math.round(x), Math.round(y), color, false);
    }

    public static void drawStrictCenteredText(DrawContext context, TextRenderer tr, String text, float centerX, float y, int color) {
        int w = tr.getWidth(text);
        context.drawText(tr, text, Math.round(centerX - w / 2.0f), Math.round(y), color, false);
    }

    public static void drawGlassPanel(DrawContext context, float x, float y, float width, float height, float radius) {
        drawRoundedRect(context, x + 2, y + 3, width, height, radius, 0x55000000);
        drawRoundedRect(context, x, y, width, height, radius, GLASS_BG);
        drawRoundedOutline(context, x, y, width, height, radius, 1.0f, 0x38FFFFFF, 0x18FFFFFF);
    }

    public static void drawMattePanel(DrawContext context, float x, float y, float width, float height, float radius) {
        drawRoundedRect(context, x + 2, y + 3, width, height, radius, 0x66000000);
        drawRoundedRect(context, x, y, width, height, radius, MATTE_BG);
        drawRoundedOutline(context, x, y, width, height, radius, 1.0f, 0x45FFFFFF, 0x20FFFFFF);
    }

    public static void drawRoundedRect(DrawContext context, float x, float y, float width, float height, float radius, int color) {
        if (width <= 0 || height <= 0) return;
        int ix = Math.round(x);
        int iy = Math.round(y);
        int iw = Math.round(width);
        int ih = Math.round(height);
        int r = Math.min(Math.round(radius), Math.min(iw, ih) / 2);

        if (r <= 1) {
            context.fill(ix, iy, ix + iw, iy + ih, color);
            return;
        }

        context.fill(ix + r, iy, ix + iw - r, iy + ih, color);
        context.fill(ix, iy + r, ix + r, iy + ih - r, color);
        context.fill(ix + iw - r, iy + r, ix + iw, iy + ih - r, color);

        for (int dy = 0; dy < r; dy++) {
            double distY = r - dy - 0.5;
            int dx = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - distY * distY)));
            context.fill(ix + dx, iy + dy, ix + r, iy + dy + 1, color);
            context.fill(ix + iw - r, iy + dy, ix + iw - dx, iy + dy + 1, color);
            context.fill(ix + dx, iy + ih - dy - 1, ix + r, iy + ih - dy, color);
            context.fill(ix + iw - r, iy + ih - dy - 1, ix + iw - dx, iy + ih - dy, color);
        }
    }

    public static void drawRoundedOutline(DrawContext context, float x, float y, float width, float height, float radius, float lineWidth, int color1, int color2) {
        if (width <= 0 || height <= 0) return;
        radius = Math.min(radius, Math.min(width, height) / 2.0f);

        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();

        float a1 = ((color1 >> 24) & 0xFF) / 255.0f, r1 = ((color1 >> 16) & 0xFF) / 255.0f, g1 = ((color1 >> 8) & 0xFF) / 255.0f, b1 = (color1 & 0xFF) / 255.0f;
        float a2 = ((color2 >> 24) & 0xFF) / 255.0f, r2 = ((color2 >> 16) & 0xFF) / 255.0f, g2 = ((color2 >> 8) & 0xFF) / 255.0f, b2 = (color2 & 0xFF) / 255.0f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        RenderSystem.lineWidth(lineWidth);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);

        int segments = 12;
        for (int c = 0; c < 4; c++) {
            float cx = (c == 0 || c == 1) ? (x + width - radius) : (x + radius);
            float cy = (c == 1 || c == 2) ? (y + height - radius) : (y + radius);
            float startAngle = (float) (c * Math.PI / 2.0);

            for (int i = 0; i <= segments; i++) {
                float angle = startAngle + (float) (i * Math.PI / (2.0 * segments));
                float vx = cx + (float) Math.sin(angle) * radius;
                float vy = cy + (float) Math.cos(angle) * radius;

                float t = ((vx - x) / width + (vy - y) / height) / 2.0f;
                t = Math.max(0.0f, Math.min(1.0f, t));

                float r = r1 + (r2 - r1) * t;
                float g = g1 + (g2 - g1) * t;
                float b = b1 + (b2 - b1) * t;
                float a = a1 + (a2 - a1) * t;

                buffer.vertex(matrix, vx, vy, 0).color(r, g, b, a);
            }
        }
        buffer.vertex(matrix, x + width - radius, y, 0).color(r1, g1, b1, a1);

        BuiltBuffer built = buffer.endNullable();
        if (built != null) {
            BufferRenderer.drawWithGlobalProgram(built);
        }
        RenderSystem.lineWidth(1.0f);
        RenderSystem.disableBlend();
    }
}
