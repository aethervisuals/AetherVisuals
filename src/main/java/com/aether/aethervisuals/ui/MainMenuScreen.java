package com.aether.aethervisuals.ui;

import com.aether.aethervisuals.util.animation.Animation;
import com.aether.aethervisuals.util.animation.Easing;
import com.aether.aethervisuals.util.render.Render2D;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class MainMenuScreen extends Screen {

    private final Animation fadeAnim = new Animation(Easing.EASE_OUT_CUBIC, 650);
    private final List<MenuBtn> buttons = new ArrayList<>();
    private boolean showAccountPopup = false;
    private String nickInput = "";

    private static class MenuBtn {
        final String label;
        final Runnable action;
        float x, y, w, h;

        MenuBtn(String label, Runnable action) {
            this.label = label;
            this.action = action;
        }
    }

    public MainMenuScreen() {
        super(Text.literal("AetherVisuals Menu"));
    }

    @Override
    protected void init() {
        super.init();
        fadeAnim.setValue(0.0);
        fadeAnim.animateTo(1.0);
        buttons.clear();

        if (this.client != null) {
            nickInput = this.client.getSession().getUsername();
        }

        buttons.add(new MenuBtn("Singleplayer", () -> {
            if (this.client != null) this.client.setScreen(new SelectWorldScreen(this));
        }));
        buttons.add(new MenuBtn("Multiplayer", () -> {
            if (this.client != null) this.client.setScreen(new MultiplayerScreen(this));
        }));
        buttons.add(new MenuBtn("Accounts", () -> {
            showAccountPopup = !showAccountPopup;
        }));
        buttons.add(new MenuBtn("Options", () -> {
            if (this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options));
        }));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        float anim = fadeAnim.getFloat();

        // Строгий чёрно-белый / графитовый фон с мягкой виньеткой
        context.fill(0, 0, this.width, this.height, 0xFF0A0A0C);
        Render2D.drawRoundedRect(context, 16, 16, this.width - 32, this.height - 32, 14.0f, 0xFF0E0E11);
        Render2D.drawRoundedOutline(context, 16, 16, this.width - 32, this.height - 32, 14.0f, 1.0f, 0x22FFFFFF, 0x10FFFFFF);

        float centerX = this.width / 2.0f;
        float centerY = this.height / 2.0f;
        float slideY = (1.0f - anim) * 14.0f;

        // Крупный двухстрочный логотип по центру (как на референсе)
        context.getMatrices().push();
        context.getMatrices().translate(centerX, centerY - 76 + slideY, 0);
        context.getMatrices().scale(3.1f, 3.1f, 1.0f);
        Render2D.drawStrictCenteredText(context, this.textRenderer, "AETHER", 0, 0, 0xFFFFFFFF);
        context.getMatrices().pop();

        context.getMatrices().push();
        context.getMatrices().translate(centerX, centerY - 46 + slideY, 0);
        context.getMatrices().scale(1.15f, 1.15f, 1.0f);
        Render2D.drawStrictCenteredText(context, this.textRenderer, "V  I  S  U  A  L  S", 0, 0, 0xFF9A9AA4);
        context.getMatrices().pop();

        // Тонкие стеклянные кнопки по центру столбиком
        float btnW = 146.0f;
        float btnH = 20.0f;
        float startY = centerY - 22 + slideY;

        for (int i = 0; i < buttons.size(); i++) {
            MenuBtn btn = buttons.get(i);
            btn.x = centerX - btnW / 2.0f;
            btn.y = startY + i * 24.0f;
            btn.w = btnW;
            btn.h = btnH;

            boolean hovered = isHovered(mouseX, mouseY, btn.x, btn.y, btn.w, btn.h);
            int bg = hovered ? 0x33FFFFFF : 0x55121216;
            int border = hovered ? 0xAAFFFFFF : 0x2AFFFFFF;
            int textCol = hovered ? 0xFFFFFFFF : 0xFFD0D0D8;

            Render2D.drawRoundedRect(context, btn.x, btn.y, btn.w, btn.h, 5.0f, bg);
            Render2D.drawRoundedOutline(context, btn.x, btn.y, btn.w, btn.h, 5.0f, 1.0f, border, border);
            Render2D.drawStrictCenteredText(context, this.textRenderer, btn.label, centerX, btn.y + 6, textCol);
        }

        // Компактная кнопка выхода снизу под столбиком кнопок
        float quitW = 64.0f;
        float quitH = 18.0f;
        float quitX = centerX - quitW / 2.0f;
        float quitY = startY + buttons.size() * 24.0f + 6.0f;
        boolean quitHover = isHovered(mouseX, mouseY, quitX, quitY, quitW, quitH);

        Render2D.drawRoundedRect(context, quitX, quitY, quitW, quitH, 5.0f, quitHover ? 0x33FFFFFF : 0x44121216);
        Render2D.drawRoundedOutline(context, quitX, quitY, quitW, quitH, 5.0f, 1.0f, quitHover ? 0xAAFFFFFF : 0x22FFFFFF, 0x22FFFFFF);
        Render2D.drawStrictCenteredText(context, this.textRenderer, "Quit", centerX, quitY + 5, quitHover ? 0xFFFFFFFF : 0xFF8A8A94);

        // Плашка текущего ника и версии внизу экрана
        String userText = "Logged in as " + nickInput;
        Render2D.drawStrictCenteredText(context, this.textRenderer, userText, centerX, this.height - 32, 0xFF7A7A84);
                // Всплывающее окно смены ника (Accounts)
        if (showAccountPopup) {
            float popW = 180.0f;
            float popH = 74.0f;
            float popX = centerX - popW / 2.0f;
            float popY = centerY - popH / 2.0f;

            context.fill(0, 0, this.width, this.height, 0x99000000);
            Render2D.drawMattePanel(context, popX, popY, popW, popH, 8.0f);
            Render2D.drawStrictCenteredText(context, this.textRenderer, "CHANGE NICKNAME", centerX, popY + 10, 0xFFFFFFFF);

            Render2D.drawRoundedRect(context, popX + 12, popY + 26, popW - 24, 18, 4.0f, 0xFF16161B);
            Render2D.drawRoundedOutline(context, popX + 12, popY + 26, popW - 24, 18, 4.0f, 1.0f, 0x55FFFFFF, 0x33FFFFFF);
            Render2D.drawStrictText(context, this.textRenderer, nickInput + "_", popX + 18, popY + 31, 0xFFFFFFFF);

            Render2D.drawRoundedRect(context, popX + 12, popY + 49, popW - 24, 16, 4.0f, 0x33FFFFFF);
            Render2D.drawStrictCenteredText(context, this.textRenderer, "APPLY & CLOSE", centerX, popY + 53, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            float centerX = this.width / 2.0f;
            float centerY = this.height / 2.0f;

            if (showAccountPopup) {
                float popW = 180.0f;
                float popH = 74.0f;
                float popX = centerX - popW / 2.0f;
                float popY = centerY - popH / 2.0f;
                if (isHovered(mouseX, mouseY, popX + 12, popY + 49, popW - 24, 16)) {
                    applyNickname();
                    showAccountPopup = false;
                    return true;
                }
                if (!isHovered(mouseX, mouseY, popX, popY, popW, popH)) {
                    showAccountPopup = false;
                    return true;
                }
                return true;
            }

            for (MenuBtn btn : buttons) {
                if (isHovered(mouseX, mouseY, btn.x, btn.y, btn.w, btn.h)) {
                    btn.action.run();
                    return true;
                }
            }

            float quitW = 64.0f;
            float quitH = 18.0f;
            float quitX = centerX - quitW / 2.0f;
            float quitY = (centerY - 22) + buttons.size() * 24.0f + 6.0f;
            if (isHovered(mouseX, mouseY, quitX, quitY, quitW, quitH)) {
                if (this.client != null) this.client.scheduleStop();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (showAccountPopup) {
            if (keyCode == 256) { // ESC
                showAccountPopup = false;
                return true;
            }
            if (keyCode == 259 && !nickInput.isEmpty()) { // BACKSPACE
                nickInput = nickInput.substring(0, nickInput.length() - 1);
                return true;
            }
            if (keyCode == 257) { // ENTER
                applyNickname();
                showAccountPopup = false;
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (showAccountPopup && nickInput.length() < 16 && chr >= 32) {
            nickInput += chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    private void applyNickname() {
        if (this.client == null || nickInput.trim().isEmpty()) return;
        try {
            net.minecraft.client.session.Session old = this.client.getSession();
            net.minecraft.client.session.Session updated = new net.minecraft.client.session.Session(
                nickInput.trim(),
                old.getUuidOrNull(),
                old.getAccessToken(),
                old.getXuid(),
                old.getClientId(),
                old.getAccountType()
            );
            java.lang.reflect.Field field = net.minecraft.client.MinecraftClient.class.getDeclaredField("session");
            field.setAccessible(true);
            field.set(this.client, updated);
        } catch (Exception ignored) {
        }
    }

    private boolean isHovered(double mouseX, double mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
