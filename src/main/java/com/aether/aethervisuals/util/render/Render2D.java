package com.aether.aethervisuals.util.render;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class Render2D {

    public static final Identifier CUSTOM_FONT_ID = Identifier.of("aethervisuals", "aether");
    public static final Style CUSTOM_FONT_STYLE = Style.EMPTY.withFont(CUSTOM_FONT_ID);

    // Язык клиента: false = English (US), true = Русский (RU)
    public static boolean isRussian = true;

    public static String tr(String ru, String en) {
        return isRussian ? ru : en;
    }

    public static Text styledText(String raw) {
        return Text.literal(raw).setStyle(CUSTOM_FONT_STYLE);
    }

    public static int getCustomWidth(TextRenderer tr, String text) {
        return tr.getWidth(styledText(text));
    }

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
        new ThemePreset("Mono",     0xFFFFFFFF, 0xFFA0A0A8),
        new ThemePreset("Sakura",   0xFFFFB7C5, 0xFFF472B6),
        new ThemePreset("Mint",     0xFF6EE7B7, 0xFF34D399),
        new ThemePreset("Lavender", 0xFFC4B5FD, 0xFFA78BFA),
        new ThemePreset("Sky",      0xFF7DD3FC, 0xFF38BDF8),
        new ThemePreset("Peach",    0xFFFDBA74, 0xFFFB923C)
    };

    public static int currentThemeIndex = 0;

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
        context.drawText(tr, styledText(text), Math.round(x), Math.round(y), color, false);
    }

    public static void drawStrictCenteredText(DrawContext context, TextRenderer tr, String text, float centerX, float y, int color) {
        Text t = styledText(text);
        int w = tr.getWidth(t);
        context.drawText(tr, t, Math.round(centerX - w / 2.0f), Math.round(y), color, false);
    }

    public static void drawGlassPanel(DrawContext context, float x, float y, float width, float height, float radius) {
        drawRoundedRect(context, x + 2, y + 3, width, height, radius, 0x55000000);
        drawRoundedRect(context, x, y, width, height, radius, GLASS_BG);
        drawRoundedOutline(context, x, y, width, height, radius, 1.0f, 0x44FFFFFF, 0x22FFFFFF);
    }

    public static void drawMattePanel(DrawContext context, float x, float y, float width, float height, float radius) {
        drawRoundedRect(context, x + 2, y + 3, width, height, radius, 0x66000000);
        drawRoundedRect(context, x, y, width, height, radius, MATTE_BG);
        drawRoundedOutline(context, x, y, width, height, radius, 1.0f, 0x55FFFFFF, 0x28FFFFFF);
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
        int ix = Math.round(x);
        int iy = Math.round(y);
        int iw = Math.round(width);
        int ih = Math.round(height);
        int r = Math.min(Math.round(radius), Math.min(iw, ih) / 2);

        context.fill(ix + r, iy, ix + iw - r, iy + 1, color1);
        context.fill(ix + r, iy + ih - 1, ix + iw - r, iy + ih, color2);
        context.fill(ix, iy + r, ix + 1, iy + ih - r, color1);
        context.fill(ix + iw - 1, iy + r, ix + iw, iy + ih - r, color2);

        if (r > 1) {
            for (int dy = 0; dy < r; dy++) {
                double distY = r - dy - 0.5;
                int dx = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - distY * distY)));
                double nextDistY = r - (dy + 1) - 0.5;
                int nextDx = (dy + 1 < r) ? (int) Math.round(r - Math.sqrt(Math.max(0, r * r - nextDistY * nextDistY))) : r;
                int span = Math.max(1, dx - nextDx);

                context.fill(ix + dx - span + 1, iy + dy, ix + dx + 1, iy + dy + 1, color1);
                context.fill(ix + iw - dx - 1, iy + dy, ix + iw - dx + span, iy + dy + 1, color1);
                context.fill(ix + dx - span + 1, iy + ih - dy - 1, ix + dx + 1, iy + ih - dy, color2);
                context.fill(ix + iw - dx - 1, iy + ih - dy - 1, ix + iw - dx + span, iy + ih - dy, color2);
            }
        }
    }
}
