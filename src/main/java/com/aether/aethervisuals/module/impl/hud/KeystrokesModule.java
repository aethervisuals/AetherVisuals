package com.aether.aethervisuals.module.impl.hud;

import com.aether.aethervisuals.module.Category;
import com.aether.aethervisuals.module.Module;
import com.aether.aethervisuals.ui.ClickGuiScreen;
import com.aether.aethervisuals.util.animation.Animation;
import com.aether.aethervisuals.util.animation.Easing;
import com.aether.aethervisuals.util.render.Render2D;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class KeystrokesModule extends Module {

    private final Animation animW = new Animation(Easing.EASE_OUT_QUAD, 110);
    private final Animation animA = new Animation(Easing.EASE_OUT_QUAD, 110);
    private final Animation animS = new Animation(Easing.EASE_OUT_QUAD, 110);
    private final Animation animD = new Animation(Easing.EASE_OUT_QUAD, 110);
    private final Animation animSpace = new Animation(Easing.EASE_OUT_QUAD, 110);
    private final Animation animLmb = new Animation(Easing.EASE_OUT_QUAD, 110);
    private final Animation animRmb = new Animation(Easing.EASE_OUT_QUAD, 110);

    private final List<Long> leftClicks = new ArrayList<>();
    private final List<Long> rightClicks = new ArrayList<>();
    private boolean wasLmbPressed = false;
    private boolean wasRmbPressed = false;

    public float x = -1.0f;
    public float y = -1.0f;
    public final float width = 78.0f;
    public final float height = 87.0f;

    public KeystrokesModule() {
        super("Keystrokes", "Отображает нажатия клавиш WASD, пробела и CPS", Category.HUD);
        setEnabled(true);
    }

    @Override
    public void onRender2D(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.textRenderer == null) return;

        int sw = client.getWindow().getScaledWidth();
        int sh = client.getWindow().getScaledHeight();

        // Ставим по умолчанию правее хотбара, чтобы чат никогда не перекрывал
        if (x < 0 || y < 0) {
            x = (sw / 2.0f) + 102.0f;
            y = sh - 92.0f;
        }

        // Не даем улететь за пределы экрана
        x = Math.max(4.0f, Math.min(x, sw - width - 4.0f));
        y = Math.max(4.0f, Math.min(y, sh - height - 4.0f));

        long handle = client.getWindow().getHandle();
        long now = System.currentTimeMillis();

        boolean lmb = isKeyDown(client, handle, client.options.attackKey);
        boolean rmb = isKeyDown(client, handle, client.options.useKey);

        if (lmb && !wasLmbPressed) leftClicks.add(now);
        if (rmb && !wasRmbPressed) rightClicks.add(now);
        wasLmbPressed = lmb;
        wasRmbPressed = rmb;

        cleanOldClicks(leftClicks, now);
        cleanOldClicks(rightClicks, now);

        // Поднимаем слой отрисовки выше чата и сбрасываем прозрачность
        context.getMatrices().push();
        context.getMatrices().translate(0.0f, 0.0f, 250.0f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        float keySize = 24.0f;
        float gap = 3.0f;

        drawKey(context, client, handle, client.options.forwardKey, "W", animW, x + keySize + gap, y, keySize, keySize);

        float row2Y = y + keySize + gap;
        drawKey(context, client, handle, client.options.leftKey, "A", animA, x, row2Y, keySize, keySize);
        drawKey(context, client, handle, client.options.backKey, "S", animS, x + keySize + gap, row2Y, keySize, keySize);
        drawKey(context, client, handle, client.options.rightKey, "D", animD, x + (keySize + gap) * 2, row2Y, keySize, keySize);

        float row3Y = row2Y + keySize + gap;
        float totalWidth = keySize * 3 + gap * 2;
        float mouseKeyW = (totalWidth - gap) / 2.0f;

        drawMouseKey(context, lmb, "LMB", leftClicks.size() + " CPS", animLmb, x, row3Y, mouseKeyW, keySize);
        drawMouseKey(context, rmb, "RMB", rightClicks.size() + " CPS", animRmb, x + mouseKeyW + gap, row3Y, mouseKeyW, keySize);

        float row4Y = row3Y + keySize + gap;
        drawKey(context, client, handle, client.options.jumpKey, "SPACE", animSpace, x, row4Y, totalWidth, 18.0f);

        if (client.currentScreen instanceof ClickGuiScreen || client.currentScreen instanceof ChatScreen) {
            Render2D.drawRoundedOutline(context, x - 2, y - 2, width + 4, height + 4, 5.0f, 1.0f, Render2D.ACCENT_PURPLE, Render2D.ACCENT_CYAN);
        }

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        context.getMatrices().pop();
    }

    private boolean isKeyDown(MinecraftClient client, long handle, KeyBinding key) {
        if (client.currentScreen != null) return false;
        InputUtil.Key bound = InputUtil.fromTranslationKey(key.getBoundKeyTranslationKey());
        if (bound.getCategory() == InputUtil.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(handle, bound.getCode()) == GLFW.GLFW_PRESS;
        } else if (bound.getCategory() == InputUtil.Type.KEYSYM && bound.getCode() != GLFW.GLFW_KEY_UNKNOWN) {
            return InputUtil.isKeyPressed(handle, bound.getCode());
        }
        return key.isPressed();
    }

    private void drawKey(DrawContext context, MinecraftClient client, long handle, KeyBinding key, String label,
                         Animation anim, float x, float y, float w, float h) {
        boolean pressed = isKeyDown(client, handle, key);
        anim.animateTo(pressed ? 1.0 : 0.0);
        float progress = anim.getFloat();

        Render2D.drawMattePanel(context, x, y, w, h, 5.0f);

        if (progress > 0.01f) {
            int alpha = (int) (progress * 165);
            int highlight = (alpha << 24) | (Render2D.ACCENT_PURPLE & 0x00FFFFFF);
            Render2D.drawRoundedRect(context, x + 1, y + 1, w - 2, h - 2, 4.0f, highlight);
        }

        TextRenderer tr = client.textRenderer;
        int textX = (int) (x + (w - tr.getWidth(label)) / 2.0f);
        int textY = (int) (y + (h - tr.fontHeight) / 2.0f + 1);
        int textCol = (progress > 0.5f && Render2D.currentThemeIndex == 0) ? 0xFF101014 : 0xFFFFFFFF;
        context.drawText(tr, label, textX, textY, textCol, false);
    }

    private void drawMouseKey(DrawContext context, boolean pressed, String label, String cpsText,
                              Animation anim, float x, float y, float w, float h) {
        anim.animateTo(pressed ? 1.0 : 0.0);
        float progress = anim.getFloat();

        Render2D.drawMattePanel(context, x, y, w, h, 5.0f);

        if (progress > 0.01f) {
            int alpha = (int) (progress * 165);
            int highlight = (alpha << 24) | (Render2D.ACCENT_CYAN & 0x00FFFFFF);
            Render2D.drawRoundedRect(context, x + 1, y + 1, w - 2, h - 2, 4.0f, highlight);
        }

        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        int labelX = (int) (x + (w - tr.getWidth(label)) / 2.0f);
        int textCol = (progress > 0.5f && Render2D.currentThemeIndex == 0) ? 0xFF101014 : 0xFFFFFFFF;
        context.drawText(tr, label, labelX, (int) (y + 3), textCol, false);

        context.getMatrices().push();
        float scale = 0.65f;
        context.getMatrices().translate(x + w / 2.0f, y + h - 7, 0);
        context.getMatrices().scale(scale, scale, 1.0f);
        context.drawText(tr, cpsText, -tr.getWidth(cpsText) / 2, 0, textCol, false);
        context.getMatrices().pop();
    }

    private void cleanOldClicks(List<Long> clicks, long now) {
        Iterator<Long> it = clicks.iterator();
        while (it.hasNext()) {
            if (now - it.next() > 1000L) {
                it.remove();
            } else {
                break;
            }
        }
    }
}
