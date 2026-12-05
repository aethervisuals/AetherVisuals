package com.aether.aethervisuals.ui;

import com.aether.aethervisuals.AetherVisuals;
import com.aether.aethervisuals.module.impl.render.ClientSoundModule;
import com.aether.aethervisuals.util.animation.Animation;
import com.aether.aethervisuals.util.animation.Easing;
import com.aether.aethervisuals.util.render.Render2D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class MainMenuScreen extends Screen {

    private final Animation fadeAnim = new Animation(Easing.EASE_OUT_CUBIC, 650);
    private final List<MenuBtn> buttons = new ArrayList<>();
    private final List<String> savedAccounts = new ArrayList<>();
    private final List<AmbientOrb> orbs = new ArrayList<>();
    private final List<ClickRipple> ripples = new ArrayList<>();
    private final Random random = new Random();

    private boolean showAccountPopup = false;
    private String nickInput = "";
    private long lastFrameTime = System.currentTimeMillis();

    private static class AmbientOrb {
        float x, y, vx, vy, baseVx, baseVy, radius, alpha;
        AmbientOrb(float x, float y, float vx, float vy, float radius, float alpha) {
            this.x = x; this.y = y;
            this.vx = vx; this.vy = vy;
            this.baseVx = vx; this.baseVy = vy;
            this.radius = radius; this.alpha = alpha;
        }
    }

    private static class ClickRipple {
        final float x, y;
        final long startTime;
        ClickRipple(float x, float y) {
            this.x = x; this.y = y;
            this.startTime = System.currentTimeMillis();
        }
    }

    private static class MenuBtn {
        final String ruLabel;
        final String enLabel;
        final Runnable action;
        float x, y, w, h;
        MenuBtn(String ruLabel, String enLabel, Runnable action) {
            this.ruLabel = ruLabel; this.enLabel = enLabel; this.action = action;
        }
    }

    public MainMenuScreen() {
        super(Text.literal("AetherVisuals 3.0 Menu"));
    }

    @Override
    protected void init() {
        super.init();
        fadeAnim.setValue(0.0);
        fadeAnim.animateTo(1.0);
        buttons.clear();
        loadAccounts();

        if (orbs.isEmpty()) {
            for (int i = 0; i < 68; i++) {
                float ox = random.nextFloat() * Math.max(400, this.width);
                float oy = random.nextFloat() * Math.max(300, this.height);
                float angle = (float) (random.nextDouble() * Math.PI * 2.0);
                float speed = 0.25f + random.nextFloat() * 0.45f;
                float rad = 1.5f + random.nextFloat() * 2.8f;
                float al = 0.28f + random.nextFloat() * 0.55f;
                orbs.add(new AmbientOrb(ox, oy, (float) Math.cos(angle) * speed, (float) Math.sin(angle) * speed, rad, al));
            }
        }

        if (this.client != null) {
            nickInput = this.client.getSession().getUsername();
            if (!nickInput.isEmpty() && !savedAccounts.contains(nickInput)) {
                savedAccounts.add(nickInput);
                saveAccounts();
            }
        }

        if (AetherVisuals.getInstance() != null && AetherVisuals.getInstance().getModuleManager() != null) {
            ClientSoundModule soundMod = AetherVisuals.getInstance().getModuleManager().getModule(ClientSoundModule.class);
            if (soundMod != null) soundMod.playWelcomeVoice();
        }

        buttons.add(new MenuBtn("Одиночная игра", "Singleplayer", () -> {
            if (this.client != null) this.client.setScreen(new SelectWorldScreen(this));
        }));
        buttons.add(new MenuBtn("Сетевая игра", "Multiplayer", () -> {
            if (this.client != null) this.client.setScreen(new MultiplayerScreen(this));
        }));
        buttons.add(new MenuBtn("Аккаунты", "Accounts", () -> showAccountPopup = !showAccountPopup));
        buttons.add(new MenuBtn("Настройки", "Options", () -> {
            if (this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options));
        }));
    }
        @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.05f, (now - lastFrameTime) / 1000.0f);
        lastFrameTime = now;
        float anim = fadeAnim.getFloat();

        context.fill(0, 0, this.width, this.height, 0xFF0A0A0C);
        Render2D.drawRoundedRect(context, 14, 14, this.width - 28, this.height - 28, 12.0f, 0xFF0E0E11);
        Render2D.drawRoundedOutline(context, 14, 14, this.width - 28, this.height - 28, 12.0f, 1.0f, 0x22FFFFFF, 0x12FFFFFF);

        updateAndRenderParticles(context, mouseX, mouseY, dt, now);

        float centerX = this.width / 2.0f;
        float centerY = this.height / 2.0f;
        float slideY = (1.0f - anim) * 14.0f;

        context.getMatrices().push();
        context.getMatrices().translate(centerX, centerY - 78 + slideY, 0);
        context.getMatrices().scale(3.1f, 3.1f, 1.0f);
        Render2D.drawStrictCenteredText(context, this.textRenderer, "AETHER", 0, 0, 0xFFFFFFFF);
        context.getMatrices().pop();

        context.getMatrices().push();
        context.getMatrices().translate(centerX, centerY - 48 + slideY, 0);
        context.getMatrices().scale(1.15f, 1.15f, 1.0f);
        Render2D.drawStrictCenteredText(context, this.textRenderer, "V  I  S  U  A  L  S   3.0", 0, 0, 0xFF9A9AA4);
        context.getMatrices().pop();

        float btnW = 148.0f;
        float btnH = 20.0f;
        float startY = centerY - 22 + slideY;

        for (int i = 0; i < buttons.size(); i++) {
            MenuBtn btn = buttons.get(i);
            btn.x = centerX - btnW / 2.0f;
            btn.y = startY + i * 24.0f;
            btn.w = btnW;
            btn.h = btnH;

            boolean hovered = !showAccountPopup && isHovered(mouseX, mouseY, btn.x, btn.y, btn.w, btn.h);
            int bg = hovered ? 0x38FFFFFF : 0x66141418;
            int border = hovered ? 0xCCFFFFFF : 0x38FFFFFF;
            int textCol = hovered ? 0xFFFFFFFF : 0xFFD0D0D8;

            Render2D.drawRoundedRect(context, btn.x, btn.y, btn.w, btn.h, 5.0f, bg);
            Render2D.drawRoundedOutline(context, btn.x, btn.y, btn.w, btn.h, 5.0f, 1.0f, border, border);
            Render2D.drawStrictCenteredText(context, this.textRenderer, Render2D.tr(btn.ruLabel, btn.enLabel), centerX, btn.y + 6, textCol);
        }

        float quitW = 70.0f;
        float quitH = 18.0f;
        float quitX = centerX - quitW / 2.0f;
        float quitY = startY + buttons.size() * 24.0f + 6.0f;
        boolean quitHover = !showAccountPopup && isHovered(mouseX, mouseY, quitX, quitY, quitW, quitH);

        Render2D.drawRoundedRect(context, quitX, quitY, quitW, quitH, 5.0f, quitHover ? 0x38FFFFFF : 0x55141418);
        Render2D.drawRoundedOutline(context, quitX, quitY, quitW, quitH, 5.0f, 1.0f, quitHover ? 0xCCFFFFFF : 0x2CFFFFFF, 0x2CFFFFFF);
        Render2D.drawStrictCenteredText(context, this.textRenderer, Render2D.tr("Выход", "Quit"), centerX, quitY + 5, quitHover ? 0xFFFFFFFF : 0xFF8A8A94);

        String currentNick = (this.client != null) ? this.client.getSession().getUsername() : nickInput;
        Render2D.drawStrictCenteredText(context, this.textRenderer, Render2D.tr("Аккаунт: ", "Logged in as ") + currentNick, centerX, this.height - 30, 0xFF7A7A84);
        Render2D.drawStrictText(context, this.textRenderer, "AetherVisuals 2026® official", 22, this.height - 30, 0xFF6A6A74);

        if (showAccountPopup) {
            context.getMatrices().push();
            context.getMatrices().translate(0.0f, 0.0f, 200.0f);
            context.fill(0, 0, this.width, this.height, 0xD8050507);

            int visibleCount = Math.min(savedAccounts.size(), 5);
            float listHeight = visibleCount > 0 ? (visibleCount * 20.0f + 16.0f) : 22.0f;
            float popW = 204.0f;
            float popH = 82.0f + listHeight;
            float popX = centerX - popW / 2.0f;
            float popY = centerY - popH / 2.0f;

            Render2D.drawRoundedRect(context, popX, popY, popW, popH, 8.0f, 0xF2101014);
            Render2D.drawRoundedOutline(context, popX, popY, popW, popH, 8.0f, 1.0f, 0x55FFFFFF, 0x33FFFFFF);
            Render2D.drawStrictCenteredText(context, this.textRenderer, Render2D.tr("МЕНЕДЖЕР АККАУНТОВ", "ACCOUNT MANAGER"), centerX, popY + 10, 0xFFFFFFFF);

            Render2D.drawRoundedRect(context, popX + 12, popY + 25, popW - 24, 18, 4.0f, 0xFF18181E);
            Render2D.drawRoundedOutline(context, popX + 12, popY + 25, popW - 24, 18, 4.0f, 1.0f, 0x55FFFFFF, 0x33FFFFFF);
            Render2D.drawStrictText(context, this.textRenderer, nickInput + "_", popX + 18, popY + 30, 0xFFFFFFFF);

            float halfW = (popW - 30) / 2.0f;
            float btnRowY = popY + 48;

            boolean hoverApply = isHovered(mouseX, mouseY, popX + 12, btnRowY, halfW, 18);
            Render2D.drawRoundedRect(context, popX + 12, btnRowY, halfW, 18, 4.0f, hoverApply ? 0x55FFFFFF : 0x33FFFFFF);
            Render2D.drawRoundedOutline(context, popX + 12, btnRowY, halfW, 18, 4.0f, 1.0f, 0x88FFFFFF, 0x55FFFFFF);
            Render2D.drawStrictCenteredText(context, this.textRenderer, "APPLY", popX + 12 + halfW / 2.0f, btnRowY + 5, 0xFFFFFFFF);

            boolean hoverClose = isHovered(mouseX, mouseY, popX + 18 + halfW, btnRowY, halfW, 18);
            Render2D.drawRoundedRect(context, popX + 18 + halfW, btnRowY, halfW, 18, 4.0f, hoverClose ? 0x44FF5555 : 0x26FFFFFF);
            Render2D.drawRoundedOutline(context, popX + 18 + halfW, btnRowY, halfW, 18, 4.0f, 1.0f, 0x44FFFFFF, 0x33FFFFFF);
            Render2D.drawStrictCenteredText(context, this.textRenderer, "CLOSE", popX + 18 + halfW + halfW / 2.0f, btnRowY + 5, 0xFFD0D0D8);

            float listTopY = btnRowY + 25;
            Render2D.drawStrictText(context, this.textRenderer, Render2D.tr("СОХРАНЁННЫЕ АККАУНТЫ:", "SAVED ACCOUNTS:"), popX + 12, listTopY, 0xFF8A8A94);
            listTopY += 12;

            if (savedAccounts.isEmpty()) {
                Render2D.drawStrictCenteredText(context, this.textRenderer, Render2D.tr("Список пуст", "Empty list"), centerX, listTopY + 2, 0xFF666670);
            } else {
                for (int i = 0; i < visibleCount; i++) {
                    String acc = savedAccounts.get(i);
                    float rowY = listTopY + i * 20.0f;
                    float rowW = popW - 46;
                    boolean isCurrent = acc.equalsIgnoreCase(currentNick);
                    boolean rowHover = isHovered(mouseX, mouseY, popX + 12, rowY, rowW, 16);

                    int rowBg = isCurrent ? 0x33FFFFFF : (rowHover ? 0x22FFFFFF : 0xFF15151A);
                    int rowBorder = isCurrent ? 0xAAFFFFFF : 0x22FFFFFF;
                    Render2D.drawRoundedRect(context, popX + 12, rowY, rowW, 16, 4.0f, rowBg);
                    Render2D.drawRoundedOutline(context, popX + 12, rowY, rowW, 16, 4.0f, 1.0f, rowBorder, rowBorder);

                    String prefix = isCurrent ? "> " : "";
                    Render2D.drawStrictText(context, this.textRenderer, prefix + acc, popX + 17, rowY + 4, isCurrent ? 0xFFFFFFFF : 0xFFBBBBCA);

                    float delX = popX + popW - 28;
                    boolean delHover = isHovered(mouseX, mouseY, delX, rowY, 16, 16);
                    Render2D.drawRoundedRect(context, delX, rowY, 16, 16, 4.0f, delHover ? 0xAAFF4444 : 0x44FF4444);
                    Render2D.drawRoundedOutline(context, delX, rowY, 16, 16, 4.0f, 1.0f, 0x66FF5555, 0x66FF5555);
                    Render2D.drawStrictCenteredText(context, this.textRenderer, "X", delX + 8, rowY + 4, 0xFFFFFFFF);
                }
            }
            context.getMatrices().pop();
        }
    }
        private void updateAndRenderParticles(DrawContext context, int mouseX, int mouseY, float dt, long now) {
        Iterator<ClickRipple> ripIt = ripples.iterator();
        while (ripIt.hasNext()) {
            ClickRipple rip = ripIt.next();
            float age = (now - rip.startTime) / 950.0f;
            if (age >= 1.0f) {
                ripIt.remove();
                continue;
            }
            float ease = 1.0f - (float) Math.pow(1.0f - age, 3.0);
            float radius = 8.0f + ease * 155.0f;
            float fade = (1.0f - age);

            drawSoftRing(context, rip.x, rip.y, radius, (int) (fade * 175), 96);
            if (radius > 16.0f) drawSoftRing(context, rip.x, rip.y, radius - 5.0f, (int) (fade * 75), 72);
            if (radius > 26.0f) drawSoftRing(context, rip.x, rip.y, radius - 11.0f, (int) (fade * 35), 64);
        }

        for (AmbientOrb orb : orbs) {
            float dx = orb.x - mouseX;
            float dy = orb.y - mouseY;
            float distSq = dx * dx + dy * dy;
            float repelRadius = 68.0f;
            if (distSq < repelRadius * repelRadius && distSq > 0.01f) {
                float dist = (float) Math.sqrt(distSq);
                float force = (1.0f - dist / repelRadius) * 6.5f;
                orb.vx += (dx / dist) * force;
                orb.vy += (dy / dist) * force;
            }

            for (ClickRipple rip : ripples) {
                float age = (now - rip.startTime) / 950.0f;
                float waveR = 8.0f + (1.0f - (float) Math.pow(1.0f - age, 3.0)) * 155.0f;
                float rdx = orb.x - rip.x;
                float rdy = orb.y - rip.y;
                float rDist = (float) Math.sqrt(rdx * rdx + rdy * rdy);
                if (Math.abs(rDist - waveR) < 18.0f && rDist > 0.1f) {
                    orb.vx += (rdx / rDist) * 2.2f * (1.0f - age);
                    orb.vy += (rdy / rDist) * 2.2f * (1.0f - age);
                }
            }

            orb.x += orb.vx * (dt * 60.0f);
            orb.y += orb.vy * (dt * 60.0f);

            orb.vx += (orb.baseVx - orb.vx) * 0.06f;
            orb.vy += (orb.baseVy - orb.vy) * 0.06f;

            if (orb.x < -10) orb.x = this.width + 10;
            if (orb.x > this.width + 10) orb.x = -10;
            if (orb.y < -10) orb.y = this.height + 10;
            if (orb.y > this.height + 10) orb.y = -10;

            int glowAlpha = (int) (orb.alpha * 38);
            int midAlpha  = (int) (orb.alpha * 95);
            int coreAlpha = (int) (orb.alpha * 210);

            float rOuter = orb.radius * 2.4f;
            float rMid   = orb.radius * 1.45f;
            float rCore  = Math.max(1.0f, orb.radius * 0.65f);

            Render2D.drawRoundedRect(context, orb.x - rOuter, orb.y - rOuter, rOuter * 2, rOuter * 2, rOuter, (glowAlpha << 24) | 0xFFFFFF);
            Render2D.drawRoundedRect(context, orb.x - rMid, orb.y - rMid, rMid * 2, rMid * 2, rMid, (midAlpha << 24) | 0xFFFFFF);
            Render2D.drawRoundedRect(context, orb.x - rCore, orb.y - rCore, rCore * 2, rCore * 2, rCore, (coreAlpha << 24) | 0xFFFFFF);
        }
    }

    private void drawSoftRing(DrawContext context, float cx, float cy, float radius, int alpha, int points) {
        if (alpha <= 2) return;
        int col = (Math.min(255, alpha) << 24) | 0xFFFFFF;
        for (int i = 0; i < points; i++) {
            double a = (Math.PI * 2.0 * i) / points;
            int px = Math.round(cx + (float) Math.cos(a) * radius);
            int py = Math.round(cy + (float) Math.sin(a) * radius);
            context.fill(px, py, px + 2, py + 2, col);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            float centerX = this.width / 2.0f;
            float centerY = this.height / 2.0f;

            if (showAccountPopup) {
                int visibleCount = Math.min(savedAccounts.size(), 5);
                float listHeight = visibleCount > 0 ? (visibleCount * 20.0f + 16.0f) : 22.0f;
                float popW = 204.0f;
                float popH = 82.0f + listHeight;
                float popX = centerX - popW / 2.0f;
                float popY = centerY - popH / 2.0f;
                float halfW = (popW - 30) / 2.0f;
                float btnRowY = popY + 48;

                if (isHovered(mouseX, mouseY, popX + 12, btnRowY, halfW, 18)) {
                    String clean = nickInput.trim();
                    if (!clean.isEmpty()) {
                        applyNickname(clean);
                        if (!savedAccounts.contains(clean)) {
                            savedAccounts.add(0, clean);
                            saveAccounts();
                        }
                    }
                    return true;
                }

                if (isHovered(mouseX, mouseY, popX + 18 + halfW, btnRowY, halfW, 18)) {
                    showAccountPopup = false;
                    return true;
                }

                float listTopY = btnRowY + 37;
                for (int i = 0; i < visibleCount; i++) {
                    float rowY = listTopY + i * 20.0f;
                    float rowW = popW - 46;
                    float delX = popX + popW - 28;

                    if (isHovered(mouseX, mouseY, delX, rowY, 16, 16)) {
                        savedAccounts.remove(i);
                        saveAccounts();
                        return true;
                    }
                    if (isHovered(mouseX, mouseY, popX + 12, rowY, rowW, 16)) {
                        String chosen = savedAccounts.get(i);
                        nickInput = chosen;
                        applyNickname(chosen);
                        return true;
                    }
                }
                return true;
            }

            for (MenuBtn btn : buttons) {
                if (isHovered(mouseX, mouseY, btn.x, btn.y, btn.w, btn.h)) {
                    btn.action.run();
                    return true;
                }
            }

            float quitW = 70.0f;
            float quitH = 18.0f;
            float quitX = centerX - quitW / 2.0f;
            float quitY = (centerY - 22) + buttons.size() * 24.0f + 6.0f;
            if (isHovered(mouseX, mouseY, quitX, quitY, quitW, quitH)) {
                if (this.client != null) this.client.scheduleStop();
                return true;
            }

            ripples.add(new ClickRipple((float) mouseX, (float) mouseY));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (showAccountPopup) {
            if (keyCode == 256) { showAccountPopup = false; return true; }
            if (keyCode == 259 && !nickInput.isEmpty()) {
                nickInput = nickInput.substring(0, nickInput.length() - 1);
                return true;
            }
            if (keyCode == 257) {
                String clean = nickInput.trim();
                if (!clean.isEmpty()) {
                    applyNickname(clean);
                    if (!savedAccounts.contains(clean)) {
                        savedAccounts.add(0, clean);
                        saveAccounts();
                    }
                }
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

    private void applyNickname(String targetNick) {
        if (this.client == null || targetNick.isEmpty()) return;
        try {
            net.minecraft.client.session.Session old = this.client.getSession();
            net.minecraft.client.session.Session updated = new net.minecraft.client.session.Session(
                targetNick, old.getUuidOrNull(), old.getAccessToken(), old.getXuid(), old.getClientId(), old.getAccountType()
            );
            java.lang.reflect.Field field = MinecraftClient.class.getDeclaredField("session");
            field.setAccessible(true);
            field.set(this.client, updated);
        } catch (Exception ignored) {}
    }

    private void loadAccounts() {
        savedAccounts.clear();
        try {
            File file = new File(MinecraftClient.getInstance().runDirectory, "aether_accounts.txt");
            if (file.exists()) {
                for (String line : Files.readAllLines(file.toPath())) {
                    String s = line.trim();
                    if (!s.isEmpty() && !savedAccounts.contains(s)) savedAccounts.add(s);
                }
            }
        } catch (Exception ignored) {}
    }

    private void saveAccounts() {
        try {
            File file = new File(MinecraftClient.getInstance().runDirectory, "aether_accounts.txt");
            Files.write(file.toPath(), savedAccounts);
        } catch (Exception ignored) {}
    }

    private boolean isHovered(double mouseX, double mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
