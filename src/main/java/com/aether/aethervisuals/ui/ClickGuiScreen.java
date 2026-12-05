package com.aether.aethervisuals.ui;

import com.aether.aethervisuals.AetherVisuals;
import com.aether.aethervisuals.module.Category;
import com.aether.aethervisuals.module.Module;
import com.aether.aethervisuals.module.impl.hud.ArmorHudModule;
import com.aether.aethervisuals.module.impl.hud.CoordsModule;
import com.aether.aethervisuals.module.impl.hud.KeystrokesModule;
import com.aether.aethervisuals.module.impl.hud.PotionHudModule;
import com.aether.aethervisuals.module.impl.hud.TargetHudModule;
import com.aether.aethervisuals.module.impl.hud.WatermarkModule;
import com.aether.aethervisuals.module.impl.render.AnimationModule;
import com.aether.aethervisuals.module.impl.world.EventsModule;
import com.aether.aethervisuals.module.impl.world.FTHelperModule;
import com.aether.aethervisuals.module.settings.BooleanSetting;
import com.aether.aethervisuals.module.settings.ModeSetting;
import com.aether.aethervisuals.module.settings.NumberSetting;
import com.aether.aethervisuals.module.settings.Setting;
import com.aether.aethervisuals.util.animation.Animation;
import com.aether.aethervisuals.util.animation.Easing;
import com.aether.aethervisuals.util.render.Render2D;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class ClickGuiScreen extends Screen {

    private Category selectedCategory = Category.HUD;
    private final Animation openAnim = new Animation(Easing.EASE_OUT_CUBIC, 240);

    private String searchQuery = "";
    private boolean searchFocused = false;
    private final Set<Module> expandedModules = new HashSet<>();
    private float scrollOffset = 0.0f;

    private Module draggingModule = null;
    private float dragOffsetX = 0.0f;
    private float dragOffsetY = 0.0f;

    public ClickGuiScreen() {
        super(Text.literal("AetherVisuals 3.0 Interface"));
    }

    @Override
    protected void init() {
        super.init();
        openAnim.setValue(0.0);
        openAnim.animateTo(1.0);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x88050507);
        highlightHudBounds(context, mouseX, mouseY);

        AnimationModule animMod = AetherVisuals.getInstance().getModuleManager().getModule(AnimationModule.class);
        boolean useAnim = animMod != null && animMod.isEnabled();
        float anim = useAnim ? openAnim.getFloat() : 1.0f;

        float panelW = 404.0f;
        float panelH = 264.0f;
        float panelX = (this.width - panelW) / 2.0f - 36.0f;
        float panelY = (this.height - panelH) / 2.0f;

        float scale = 0.92f + 0.08f * anim;
        context.getMatrices().push();
        context.getMatrices().translate(panelX + panelW / 2.0f, panelY + panelH / 2.0f, 0);
        context.getMatrices().scale(scale, scale, 1.0f);
        context.getMatrices().translate(-(panelX + panelW / 2.0f), -(panelY + panelH / 2.0f), 0);

        Render2D.drawGlassPanel(context, panelX, panelY, panelW, panelH, 10.0f);

        float sidebarW = 106.0f;
        Render2D.drawRoundedRect(context, panelX + 4, panelY + 4, sidebarW - 4, panelH - 8, 8.0f, 0x6608080A);

        Render2D.drawStrictCenteredText(context, this.textRenderer, "AETHER // 3.0", panelX + sidebarW / 2.0f, panelY + 14, 0xFFFFFFFF);
        Render2D.drawStrictCenteredText(context, this.textRenderer, "VISUAL SYSTEM", panelX + sidebarW / 2.0f, panelY + 25, 0xFF8E8E96);

        float catY = panelY + 42;
        for (Category category : Category.values()) {
            boolean isSelected = (category == selectedCategory && searchQuery.isEmpty());
            if (isSelected) {
                Render2D.drawRoundedRect(context, panelX + 10, catY, sidebarW - 16, 18, 5.0f, 0x26FFFFFF);
                Render2D.drawRoundedOutline(context, panelX + 10, catY, sidebarW - 16, 18, 5.0f, 1.0f, Render2D.ACCENT_PURPLE, Render2D.ACCENT_CYAN);
            }
            int textColor = isSelected ? 0xFFFFFFFF : 0xFF8A8A93;
            Render2D.drawStrictText(context, this.textRenderer, localizeCategory(category), panelX + 18, catY + 5, textColor);
            catY += 21;
        }

        // Круглые флаги России и США над фигуркой игрока
        float flagY = panelY + panelH - 60;
        float ruFlagX = panelX + 22;
        float usFlagX = panelX + 54;
        drawRoundRuFlag(context, ruFlagX, flagY, 14, Render2D.isRussian);
        drawRoundUsFlag(context, usFlagX, flagY, 14, !Render2D.isRussian);

        // Фигурка игрока внизу сайдбара
        if (this.client != null && this.client.player != null) {
            int boxX = (int) (panelX + 10);
            int boxY = (int) (panelY + panelH - 41);
            Render2D.drawRoundedRect(context, boxX, boxY, sidebarW - 16, 31, 6.0f, 0x44141418);
            InventoryScreen.drawEntity(context, boxX + 2, boxY + 2, boxX + 24, boxY + 29, 13, 0.0625f, mouseX, mouseY, this.client.player);
            String nick = this.client.player.getName().getString();
            if (Render2D.getCustomWidth(this.textRenderer, nick) > 54) {
                nick = this.textRenderer.trimToWidth(nick, 48) + "..";
            }
            Render2D.drawStrictText(context, this.textRenderer, nick, boxX + 28, boxY + 6, 0xFFFFFFFF);
            Render2D.drawStrictText(context, this.textRenderer, Render2D.tr("В СЕТИ", "ONLINE"), boxX + 28, boxY + 17, Render2D.ACCENT_PURPLE);
        }
                float contentX = panelX + sidebarW + 12;
        float contentW = panelW - sidebarW - 20;
        float searchY = panelY + 10;
        Render2D.drawRoundedRect(context, contentX, searchY, contentW, 18, 5.0f, 0x55121216);
        Render2D.drawRoundedOutline(context, contentX, searchY, contentW, 18, 5.0f, 1.0f, searchFocused ? Render2D.ACCENT_PURPLE : 0x28FFFFFF, 0x20FFFFFF);

        String searchText = searchQuery.isEmpty() && !searchFocused
                ? Render2D.tr("ПОИСК МОДУЛЯ...", "SEARCH MODULE...")
                : searchQuery + (searchFocused ? "_" : "");
        int searchColor = searchQuery.isEmpty() && !searchFocused ? 0xFF7A7A82 : 0xFFFFFFFF;
        Render2D.drawStrictText(context, this.textRenderer, searchText, contentX + 8, searchY + 5, searchColor);

        float listTop = searchY + 23;
        float listBottom = panelY + panelH - 8;
        context.enableScissor((int) contentX - 2, (int) listTop, (int) (contentX + contentW + 2), (int) listBottom);

        float modY = listTop + scrollOffset;
        List<Module> modules = getFilteredModules();

        for (Module module : modules) {
            Render2D.drawRoundedRect(context, contentX, modY, contentW, 30, 6.0f, 0x66141418);
            if (module.isEnabled()) {
                Render2D.drawRoundedOutline(context, contentX, modY, contentW, 30, 6.0f, 1.0f, Render2D.ACCENT_PURPLE, Render2D.ACCENT_CYAN);
            } else {
                Render2D.drawRoundedOutline(context, contentX, modY, contentW, 30, 6.0f, 1.0f, 0x1EFFFFFF, 0x12FFFFFF);
            }

            String mName = localizeModuleName(module.getName());
            String mDesc = localizeModuleDesc(module);
            Render2D.drawStrictText(context, this.textRenderer, mName, contentX + 10, modY + 6, 0xFFFFFFFF);
            String trimmedDesc = this.textRenderer.trimToWidth(mDesc, (int) (contentW - 48));
            Render2D.drawStrictText(context, this.textRenderer, trimmedDesc, contentX + 10, modY + 17, 0xFF8C8C94);

            float switchW = 24.0f;
            float switchH = 12.0f;
            float switchX = contentX + contentW - switchW - 10;
            float switchY = modY + (30 - switchH) / 2.0f;

            int switchBg = module.isEnabled() ? Render2D.ACCENT_PURPLE : 0xFF282830;
            Render2D.drawRoundedRect(context, switchX, switchY, switchW, switchH, 6.0f, switchBg);
            float knobX = module.isEnabled() ? switchX + switchW - 10 : switchX + 2;
            int knobColor = (module.isEnabled() && Render2D.currentThemeIndex == 0) ? 0xFF101014 : 0xFFFFFFFF;
            Render2D.drawRoundedRect(context, knobX, switchY + 2, 8, 8, 4.0f, knobColor);

            modY += 34;

            if (expandedModules.contains(module) && !module.getSettings().isEmpty()) {
                for (Setting<?> setting : module.getSettings()) {
                    if (!setting.isVisible()) continue;
                    Render2D.drawRoundedRect(context, contentX + 6, modY, contentW - 12, 18, 4.0f, 0x880E0E12);
                    Render2D.drawRoundedOutline(context, contentX + 6, modY, contentW - 12, 18, 4.0f, 1.0f, 0x22FFFFFF, 0x14FFFFFF);
                    Render2D.drawStrictText(context, this.textRenderer, localizeSetting(setting.getName()), contentX + 12, modY + 5, 0xFFD4D4DC);

                    if (setting instanceof BooleanSetting boolSet) {
                        String state = boolSet.getValue() ? Render2D.tr("ВКЛ", "ON") : Render2D.tr("ВЫКЛ", "OFF");
                        int col = boolSet.getValue() ? Render2D.ACCENT_PURPLE : 0xFF777780;
                        Render2D.drawStrictText(context, this.textRenderer, state, contentX + contentW - 14 - Render2D.getCustomWidth(this.textRenderer, state), modY + 5, col);
                    } else if (setting instanceof ModeSetting modeSet) {
                        String val = localizeSetting(modeSet.getValue());
                        Render2D.drawStrictText(context, this.textRenderer, val, contentX + contentW - 14 - Render2D.getCustomWidth(this.textRenderer, val), modY + 5, Render2D.ACCENT_PURPLE);
                    } else if (setting instanceof NumberSetting numSet) {
                        String val = String.format("%.1f", numSet.getValue());
                        Render2D.drawStrictText(context, this.textRenderer, val, contentX + contentW - 14 - Render2D.getCustomWidth(this.textRenderer, val), modY + 5, Render2D.ACCENT_PURPLE);
                    }
                    modY += 21;
                }
            }
        }
        context.disableScissor();

        // Боковая панель весенней палитры справа
        float themeX = panelX + panelW + 8.0f;
        float themeY = panelY + 34.0f;
        float themeW = 76.0f;
        float themeH = 156.0f;
        Render2D.drawGlassPanel(context, themeX, themeY, themeW, themeH, 10.0f);
        Render2D.drawStrictCenteredText(context, this.textRenderer, Render2D.tr("ЦВЕТА", "PALETTE"), themeX + themeW / 2.0f, themeY + 10, 0xFFFFFFFF);

        float itemY = themeY + 26.0f;
        for (int i = 0; i < Render2D.SPRING_THEMES.length; i++) {
            Render2D.ThemePreset preset = Render2D.SPRING_THEMES[i];
            boolean selected = (i == Render2D.currentThemeIndex);

            if (selected) {
                Render2D.drawRoundedRect(context, themeX + 6, itemY - 2, themeW - 12, 16, 4.0f, 0x26FFFFFF);
                Render2D.drawRoundedOutline(context, themeX + 6, itemY - 2, themeW - 12, 16, 4.0f, 1.0f, preset.primary, preset.secondary);
            }

            Render2D.drawRoundedRect(context, themeX + 10, itemY + 1, 10, 10, 5.0f, preset.primary);
            Render2D.drawStrictText(context, this.textRenderer, preset.name, themeX + 24, itemY + 2, selected ? 0xFFFFFFFF : 0xFF9A9AA2);
            itemY += 20.0f;
        }

        context.getMatrices().pop();
    }

    private void drawRoundRuFlag(DrawContext context, float x, float y, float size, boolean active) {
        float r = size / 2.0f;
        Render2D.drawRoundedRect(context, x, y, size, size / 3.0f + 1, r, 0xFFFFFFFF);
        context.fill(Math.round(x), Math.round(y + size / 3.0f), Math.round(x + size), Math.round(y + (size * 2.0f) / 3.0f), 0xFF0039A6);
        Render2D.drawRoundedRect(context, x, y + (size * 2.0f) / 3.0f - 1, size, size / 3.0f + 1, r, 0xFFD52B1E);
        if (active) Render2D.drawRoundedOutline(context, x - 2, y - 2, size + 4, size + 4, r + 2, 1.0f, Render2D.ACCENT_PURPLE, Render2D.ACCENT_CYAN);
    }

    private void drawRoundUsFlag(DrawContext context, float x, float y, float size, boolean active) {
        float r = size / 2.0f;
        Render2D.drawRoundedRect(context, x, y, size, size, r, 0xFFB22234);
        context.fill(Math.round(x + 1), Math.round(y + 3), Math.round(x + size - 1), Math.round(y + 5), 0xFFFFFFFF);
        context.fill(Math.round(x + 1), Math.round(y + 7), Math.round(x + size - 1), Math.round(y + 9), 0xFFFFFFFF);
        context.fill(Math.round(x + 2), Math.round(y + 11), Math.round(x + size - 2), Math.round(y + 13), 0xFFFFFFFF);
        Render2D.drawRoundedRect(context, x, y, size * 0.55f, size * 0.55f, 3.0f, 0xFF3C3B6E);
        if (active) Render2D.drawRoundedOutline(context, x - 2, y - 2, size + 4, size + 4, r + 2, 1.0f, Render2D.ACCENT_PURPLE, Render2D.ACCENT_CYAN);
    }
        private String localizeCategory(Category c) {
        if (!Render2D.isRussian) return c.name();
        return switch (c) {
            case HUD -> "ИНТЕРФЕЙС";
            case RENDER -> "РЕНДЕР";
            case WORLD -> "МИР";
            case VISUALS -> "ВИЗУАЛЫ";
            case SETTINGS -> "НАСТРОЙКИ";
        };
    }

    private String localizeModuleName(String raw) {
        if (!Render2D.isRussian) return raw;
        return switch (raw) {
            case "Watermark" -> "Ватермарка";
            case "Coords" -> "Координаты";
            case "TargetHUD" -> "Инфо о цели";
            case "Keystrokes" -> "Клавиши (CPS)";
            case "PotionHUD" -> "Эффекты зелий";
            case "ArmorHUD" -> "Прочность брони";
            case "FullBright" -> "Ночное зрение";
            case "Animation" -> "Анимации меню";
            case "NoRender" -> "Убрать эффекты";
            case "BlockOverlay" -> "Обводка блока";
            case "ClientSound" -> "Звуки клиента";
            case "ViewModel" -> "Позиция рук";
            case "TargetESP" -> "Метка на цели";
            case "KillEffect" -> "Эффект убийства";
            case "CheatRadar" -> "Чит-Радар";
            case "Arrows" -> "Стрелки к игрокам";
            case "Friends" -> "Друзья";
            case "ChinaHat" -> "Китайская шляпа";
            case "Trails" -> "След при ходьбе";
            case "JumpCircle" -> "Круги при прыжке";
            case "WorldParticles" -> "Частицы мира";
            case "HitParticles" -> "Частицы ударов";
            case "ClickPearl" -> "Бросок пёрла";
            case "CustomSky" -> "Своё небо";
            case "FTHelper" -> "Помощник FT";
            case "AucHelper" -> "Помощник Аукциона";
            case "Events" -> "Таймер ивентов";
            case "Optimisation" -> "Оптимизация FPS";
            default -> raw;
        };
    }

    private String localizeModuleDesc(Module m) {
        if (Render2D.isRussian) return m.getDescription();
        return switch (m.getName()) {
            case "Watermark" -> "Displays client logo, FPS, ping and time";
            case "Coords" -> "Shows XYZ coordinates and dimension";
            case "TargetHUD" -> "Shows combat target health and armor";
            case "Keystrokes" -> "Displays WASD, Space and CPS counters";
            case "FullBright" -> "Brightens dark caves without potions";
            case "BlockOverlay" -> "Highlights targeted block in theme color";
            case "ClientSound" -> "Toggle click sounds and welcome voice";
            case "TargetESP" -> "3D visual effect around combat target (RMB)";
            case "KillEffect" -> "Visual effect when enemy dies (RMB)";
            case "CheatRadar" -> "Shows cheat suspicion % above real players";
            case "Arrows" -> "Draws directional arrows toward players";
            case "ClickPearl" -> "Throws ender pearl on single keybind";
            case "AucHelper" -> "Highlights cheapest items on auction";
            default -> "Visual client module (Right-Click for settings)";
        };
    }

    private String localizeSetting(String raw) {
        if (Render2D.isRussian) return raw;
        return switch (raw) {
            case "Режим" -> "Mode";
            case "Кольцо" -> "Ring";
            case "Цепи" -> "Shackles";
            case "Ромбы" -> "Diamonds";
            case "Квадрат" -> "Square";
            case "Эффект" -> "Effect";
            case "Молния" -> "Lightning";
            case "Душа" -> "Soul";
            case "Взрыв" -> "Explosion";
            case "Вихрь" -> "Vortex";
            case "Стиль" -> "Style";
            case "Неон" -> "Neon";
            case "Градиент" -> "Gradient";
            case "Пульсация" -> "Pulse";
            case "Радуга" -> "Rainbow";
            case "Радиус" -> "Radius";
            case "Звуки клика" -> "Click Sounds";
            case "Голос при входе" -> "Welcome Voice";
            default -> raw;
        };
    }

    private void highlightHudBounds(DrawContext context, int mouseX, int mouseY) {
        WatermarkModule wm = AetherVisuals.getInstance().getModuleManager().getModule(WatermarkModule.class);
        if (wm != null && wm.isEnabled()) drawDragBox(context, wm.x, wm.y, wm.width, wm.height, mouseX, mouseY, draggingModule == wm);
        CoordsModule cm = AetherVisuals.getInstance().getModuleManager().getModule(CoordsModule.class);
        if (cm != null && cm.isEnabled()) drawDragBox(context, cm.x, cm.y, cm.width, cm.height, mouseX, mouseY, draggingModule == cm);
        TargetHudModule th = AetherVisuals.getInstance().getModuleManager().getModule(TargetHudModule.class);
        if (th != null && th.isEnabled()) drawDragBox(context, th.x, th.y, th.width, th.height, mouseX, mouseY, draggingModule == th);
        KeystrokesModule ks = AetherVisuals.getInstance().getModuleManager().getModule(KeystrokesModule.class);
        if (ks != null && ks.isEnabled()) drawDragBox(context, ks.x, ks.y, ks.width, ks.height, mouseX, mouseY, draggingModule == ks);
        PotionHudModule ph = AetherVisuals.getInstance().getModuleManager().getModule(PotionHudModule.class);
        if (ph != null && ph.isEnabled()) drawDragBox(context, ph.x, ph.y, ph.width, ph.height, mouseX, mouseY, draggingModule == ph);
        ArmorHudModule ah = AetherVisuals.getInstance().getModuleManager().getModule(ArmorHudModule.class);
        if (ah != null && ah.isEnabled()) drawDragBox(context, ah.x, ah.y, ah.width, ah.height, mouseX, mouseY, draggingModule == ah);
        FTHelperModule ft = AetherVisuals.getInstance().getModuleManager().getModule(FTHelperModule.class);
        if (ft != null && ft.isEnabled()) drawDragBox(context, ft.x, ft.y, ft.width, ft.height, mouseX, mouseY, draggingModule == ft);
        EventsModule ev = AetherVisuals.getInstance().getModuleManager().getModule(EventsModule.class);
        if (ev != null && ev.isEnabled()) drawDragBox(context, ev.x, ev.y, ev.width, ev.height, mouseX, mouseY, draggingModule == ev);
    }

    private void drawDragBox(DrawContext context, float x, float y, float w, float h, int mouseX, int mouseY, boolean active) {
        if (active || isHovered(mouseX, mouseY, x - 4, y - 4, w + 8, h + 8)) {
            Render2D.drawRoundedOutline(context, x - 2, y - 2, w + 4, h + 4, 4.0f, 1.0f, Render2D.ACCENT_PURPLE, Render2D.ACCENT_CYAN);
        }
    }

    private List<Module> getFilteredModules() {
        if (!searchQuery.isEmpty()) {
            String q = searchQuery.toLowerCase();
            return AetherVisuals.getInstance().getModuleManager().getModules().stream()
                    .filter(m -> m.getName().toLowerCase().contains(q) || localizeModuleName(m.getName()).toLowerCase().contains(q))
                    .collect(Collectors.toList());
        }
        return AetherVisuals.getInstance().getModuleManager().getModulesByCategory(selectedCategory);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scrollOffset += (float) (verticalAmount * 18.0);
        if (scrollOffset > 0.0f) scrollOffset = 0.0f;
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            WatermarkModule wm = AetherVisuals.getInstance().getModuleManager().getModule(WatermarkModule.class);
            if (wm != null && wm.isEnabled() && isHovered(mouseX, mouseY, wm.x, wm.y, wm.width, wm.height)) {
                draggingModule = wm; dragOffsetX = (float) mouseX - wm.x; dragOffsetY = (float) mouseY - wm.y; return true;
            }
            CoordsModule cm = AetherVisuals.getInstance().getModuleManager().getModule(CoordsModule.class);
            if (cm != null && cm.isEnabled() && isHovered(mouseX, mouseY, cm.x, cm.y, cm.width, cm.height)) {
                draggingModule = cm; dragOffsetX = (float) mouseX - cm.x; dragOffsetY = (float) mouseY - cm.y; return true;
            }
            TargetHudModule th = AetherVisuals.getInstance().getModuleManager().getModule(TargetHudModule.class);
            if (th != null && th.isEnabled() && isHovered(mouseX, mouseY, th.x, th.y, th.width, th.height)) {
                draggingModule = th; dragOffsetX = (float) mouseX - th.x; dragOffsetY = (float) mouseY - th.y; return true;
            }
            KeystrokesModule ks = AetherVisuals.getInstance().getModuleManager().getModule(KeystrokesModule.class);
            if (ks != null && ks.isEnabled() && isHovered(mouseX, mouseY, ks.x, ks.y, ks.width, ks.height)) {
                draggingModule = ks; dragOffsetX = (float) mouseX - ks.x; dragOffsetY = (float) mouseY - ks.y; return true;
            }
            PotionHudModule ph = AetherVisuals.getInstance().getModuleManager().getModule(PotionHudModule.class);
            if (ph != null && ph.isEnabled() && isHovered(mouseX, mouseY, ph.x, ph.y, ph.width, ph.height)) {
                draggingModule = ph; dragOffsetX = (float) mouseX - ph.x; dragOffsetY = (float) mouseY - ph.y; return true;
            }
            ArmorHudModule ah = AetherVisuals.getInstance().getModuleManager().getModule(ArmorHudModule.class);
            if (ah != null && ah.isEnabled() && isHovered(mouseX, mouseY, ah.x, ah.y, ah.width, ah.height)) {
                draggingModule = ah; dragOffsetX = (float) mouseX - ah.x; dragOffsetY = (float) mouseY - ah.y; return true;
            }
            FTHelperModule ft = AetherVisuals.getInstance().getModuleManager().getModule(FTHelperModule.class);
            if (ft != null && ft.isEnabled() && isHovered(mouseX, mouseY, ft.x, ft.y, ft.width, ft.height)) {
                draggingModule = ft; dragOffsetX = (float) mouseX - ft.x; dragOffsetY = (float) mouseY - ft.y; return true;
            }
            EventsModule ev = AetherVisuals.getInstance().getModuleManager().getModule(EventsModule.class);
                                                                                                     if (ev != null && ev.isEnabled() && isHovered(mouseX, mouseY, ev.x, ev.y, ev.width, ev.height)) {
                draggingModule = ev; dragOffsetX = (float) mouseX - ev.x; dragOffsetY = (float) mouseY - ev.y; return true;
            }
        }

        float panelW = 404.0f;
        float panelH = 264.0f;
        float panelX = (this.width - panelW) / 2.0f - 36.0f;
        float panelY = (this.height - panelH) / 2.0f;
        float sidebarW = 106.0f;
        float contentX = panelX + sidebarW + 12;
        float contentW = panelW - sidebarW - 20;

        if (button == 0) {
            float flagY = panelY + panelH - 60;
            if (isHovered(mouseX, mouseY, panelX + 20, flagY - 2, 18, 18)) {
                Render2D.isRussian = true;
                return true;
            }
            if (isHovered(mouseX, mouseY, panelX + 52, flagY - 2, 18, 18)) {
                Render2D.isRussian = false;
                return true;
            }

            float themeX = panelX + panelW + 8.0f;
            float themeY = panelY + 34.0f;
            float themeW = 76.0f;
            float itemY = themeY + 26.0f;
            for (int i = 0; i < Render2D.SPRING_THEMES.length; i++) {
                if (isHovered(mouseX, mouseY, themeX + 6, itemY - 2, themeW - 12, 16)) {
                    Render2D.setTheme(i);
                    return true;
                }
                itemY += 20.0f;
            }

            searchFocused = isHovered(mouseX, mouseY, contentX, panelY + 10, contentW, 18);
            float catY = panelY + 42;
            for (Category category : Category.values()) {
                if (isHovered(mouseX, mouseY, panelX + 10, catY, sidebarW - 16, 18)) {
                    selectedCategory = category;
                    searchQuery = "";
                    scrollOffset = 0.0f;
                    return true;
                }
                catY += 21;
            }
        }

        float listTop = panelY + 33;
        float listBottom = panelY + panelH - 8;
        if (mouseY >= listTop && mouseY <= listBottom) {
            float modY = listTop + scrollOffset;
            for (Module module : getFilteredModules()) {
                if (isHovered(mouseX, mouseY, contentX, modY, contentW, 30)) {
                    if (button == 0) { module.toggle(); return true; }
                    else if (button == 1 && !module.getSettings().isEmpty()) {
                        if (expandedModules.contains(module)) expandedModules.remove(module);
                        else expandedModules.add(module);
                        return true;
                    }
                }
                modY += 34;

                if (expandedModules.contains(module) && !module.getSettings().isEmpty()) {
                    for (Setting<?> setting : module.getSettings()) {
                        if (!setting.isVisible()) continue;
                        if (button == 0 && isHovered(mouseX, mouseY, contentX + 6, modY, contentW - 12, 18)) {
                            if (setting instanceof BooleanSetting boolSet) boolSet.toggle();
                            else if (setting instanceof ModeSetting modeSet) modeSet.cycle();
                            else if (setting instanceof NumberSetting numSet) {
                                double step = (numSet.getMax() - numSet.getMin()) / 10.0;
                                double next = numSet.getValue() + (step > 0 ? step : 0.5);
                                if (next > numSet.getMax()) next = numSet.getMin();
                                numSet.setValue(next);
                            }
                            return true;
                        }
                        modY += 21;
                    }
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0 && draggingModule != null) {
            float nx = (float) mouseX - dragOffsetX;
            float ny = (float) mouseY - dragOffsetY;
            if (draggingModule instanceof WatermarkModule wm) { wm.x = nx; wm.y = ny; return true; }
            if (draggingModule instanceof CoordsModule cm) { cm.x = nx; cm.y = ny; return true; }
            if (draggingModule instanceof TargetHudModule th) { th.x = nx; th.y = ny; return true; }
            if (draggingModule instanceof KeystrokesModule ks) { ks.x = nx; ks.y = ny; return true; }
            if (draggingModule instanceof PotionHudModule ph) { ph.x = nx; ph.y = ny; return true; }
            if (draggingModule instanceof ArmorHudModule ah) { ah.x = nx; ah.y = ny; return true; }
            if (draggingModule instanceof FTHelperModule ft) { ft.x = nx; ft.y = ny; return true; }
            if (draggingModule instanceof EventsModule ev) { ev.x = nx; ev.y = ny; return true; }
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingModule != null) {
            draggingModule = null;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchFocused) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) { searchFocused = false; return true; }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
                searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused && searchQuery.length() < 20) {
            searchQuery += chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    private boolean isHovered(double mouseX, double mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
