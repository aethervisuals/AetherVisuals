package com.aether.aethervisuals.mixin;

import com.aether.aethervisuals.AetherVisuals;
import com.aether.aethervisuals.module.Module;
import com.aether.aethervisuals.module.impl.hud.ArmorHudModule;
import com.aether.aethervisuals.module.impl.hud.CoordsModule;
import com.aether.aethervisuals.module.impl.hud.KeystrokesModule;
import com.aether.aethervisuals.module.impl.hud.PotionHudModule;
import com.aether.aethervisuals.module.impl.hud.TargetHudModule;
import com.aether.aethervisuals.module.impl.hud.WatermarkModule;
import com.aether.aethervisuals.module.impl.world.EventsModule;
import com.aether.aethervisuals.module.impl.world.FTHelperModule;
import com.aether.aethervisuals.util.render.Render2D;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen {

    @Unique
    private Module aether$draggingModule = null;

    @Unique
    private float aether$dragOffsetX = 0.0f;

    @Unique
    private float aether$dragOffsetY = 0.0f;

    protected ChatScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void aether$onRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        WatermarkModule wm = AetherVisuals.getInstance().getModuleManager().getModule(WatermarkModule.class);
        if (wm != null && wm.isEnabled()) aether$drawHudFrame(context, wm.x, wm.y, wm.width, wm.height, mouseX, mouseY, aether$draggingModule == wm);

        CoordsModule cm = AetherVisuals.getInstance().getModuleManager().getModule(CoordsModule.class);
        if (cm != null && cm.isEnabled()) aether$drawHudFrame(context, cm.x, cm.y, cm.width, cm.height, mouseX, mouseY, aether$draggingModule == cm);

        TargetHudModule th = AetherVisuals.getInstance().getModuleManager().getModule(TargetHudModule.class);
        if (th != null && th.isEnabled()) aether$drawHudFrame(context, th.x, th.y, th.width, th.height, mouseX, mouseY, aether$draggingModule == th);

        KeystrokesModule ks = AetherVisuals.getInstance().getModuleManager().getModule(KeystrokesModule.class);
        if (ks != null && ks.isEnabled()) aether$drawHudFrame(context, ks.x, ks.y, ks.width, ks.height, mouseX, mouseY, aether$draggingModule == ks);

        PotionHudModule ph = AetherVisuals.getInstance().getModuleManager().getModule(PotionHudModule.class);
        if (ph != null && ph.isEnabled()) aether$drawHudFrame(context, ph.x, ph.y, ph.width, ph.height, mouseX, mouseY, aether$draggingModule == ph);

        ArmorHudModule ah = AetherVisuals.getInstance().getModuleManager().getModule(ArmorHudModule.class);
        if (ah != null && ah.isEnabled()) aether$drawHudFrame(context, ah.x, ah.y, ah.width, ah.height, mouseX, mouseY, aether$draggingModule == ah);

        FTHelperModule ft = AetherVisuals.getInstance().getModuleManager().getModule(FTHelperModule.class);
        if (ft != null && ft.isEnabled()) aether$drawHudFrame(context, ft.x, ft.y, ft.width, ft.height, mouseX, mouseY, aether$draggingModule == ft);

        EventsModule ev = AetherVisuals.getInstance().getModuleManager().getModule(EventsModule.class);
        if (ev != null && ev.isEnabled()) aether$drawHudFrame(context, ev.x, ev.y, ev.width, ev.height, mouseX, mouseY, aether$draggingModule == ev);
    }

    @Unique
    private void aether$drawHudFrame(DrawContext context, float x, float y, float w, float h, int mouseX, int mouseY, boolean dragging) {
        boolean hover = aether$isHovered(mouseX, mouseY, x - 3, y - 3, w + 6, h + 6);
        int c1 = (dragging || hover) ? Render2D.ACCENT_PURPLE : 0x55FFFFFF;
        int c2 = (dragging || hover) ? Render2D.ACCENT_CYAN : 0x33FFFFFF;
        Render2D.drawRoundedOutline(context, x - 2, y - 2, w + 4, h + 4, 4.0f, 1.0f, c1, c2);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void aether$onMouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button != 0) return;

        WatermarkModule wm = AetherVisuals.getInstance().getModuleManager().getModule(WatermarkModule.class);
        if (wm != null && wm.isEnabled() && aether$isHovered(mouseX, mouseY, wm.x - 2, wm.y - 2, wm.width + 4, wm.height + 4)) {
            aether$draggingModule = wm; aether$dragOffsetX = (float) mouseX - wm.x; aether$dragOffsetY = (float) mouseY - wm.y;
            cir.setReturnValue(true); return;
        }
        CoordsModule cm = AetherVisuals.getInstance().getModuleManager().getModule(CoordsModule.class);
        if (cm != null && cm.isEnabled() && aether$isHovered(mouseX, mouseY, cm.x - 2, cm.y - 2, cm.width + 4, cm.height + 4)) {
            aether$draggingModule = cm; aether$dragOffsetX = (float) mouseX - cm.x; aether$dragOffsetY = (float) mouseY - cm.y;
            cir.setReturnValue(true); return;
        }
        TargetHudModule th = AetherVisuals.getInstance().getModuleManager().getModule(TargetHudModule.class);
        if (th != null && th.isEnabled() && aether$isHovered(mouseX, mouseY, th.x - 2, th.y - 2, th.width + 4, th.height + 4)) {
            aether$draggingModule = th; aether$dragOffsetX = (float) mouseX - th.x; aether$dragOffsetY = (float) mouseY - th.y;
            cir.setReturnValue(true); return;
        }
        KeystrokesModule ks = AetherVisuals.getInstance().getModuleManager().getModule(KeystrokesModule.class);
        if (ks != null && ks.isEnabled() && aether$isHovered(mouseX, mouseY, ks.x - 2, ks.y - 2, ks.width + 4, ks.height + 4)) {
            aether$draggingModule = ks; aether$dragOffsetX = (float) mouseX - ks.x; aether$dragOffsetY = (float) mouseY - ks.y;
            cir.setReturnValue(true); return;
        }
        PotionHudModule ph = AetherVisuals.getInstance().getModuleManager().getModule(PotionHudModule.class);
        if (ph != null && ph.isEnabled() && aether$isHovered(mouseX, mouseY, ph.x - 2, ph.y - 2, ph.width + 4, ph.height + 4)) {
            aether$draggingModule = ph; aether$dragOffsetX = (float) mouseX - ph.x; aether$dragOffsetY = (float) mouseY - ph.y;
            cir.setReturnValue(true); return;
        }
        ArmorHudModule ah = AetherVisuals.getInstance().getModuleManager().getModule(ArmorHudModule.class);
        if (ah != null && ah.isEnabled() && aether$isHovered(mouseX, mouseY, ah.x - 2, ah.y - 2, ah.width + 4, ah.height + 4)) {
            aether$draggingModule = ah; aether$dragOffsetX = (float) mouseX - ah.x; aether$dragOffsetY = (float) mouseY - ah.y;
            cir.setReturnValue(true); return;
        }
        FTHelperModule ft = AetherVisuals.getInstance().getModuleManager().getModule(FTHelperModule.class);
        if (ft != null && ft.isEnabled() && aether$isHovered(mouseX, mouseY, ft.x - 2, ft.y - 2, ft.width + 4, ft.height + 4)) {
            aether$draggingModule = ft; aether$dragOffsetX = (float) mouseX - ft.x; aether$dragOffsetY = (float) mouseY - ft.y;
            cir.setReturnValue(true); return;
        }
        EventsModule ev = AetherVisuals.getInstance().getModuleManager().getModule(EventsModule.class);
        if (ev != null && ev.isEnabled() && aether$isHovered(mouseX, mouseY, ev.x - 2, ev.y - 2, ev.width + 4, ev.height + 4)) {
            aether$draggingModule = ev; aether$dragOffsetX = (float) mouseX - ev.x; aether$dragOffsetY = (float) mouseY - ev.y;
            cir.setReturnValue(true);
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0 && aether$draggingModule != null) {
            float nx = (float) mouseX - aether$dragOffsetX;
            float ny = (float) mouseY - aether$dragOffsetY;
            if (aether$draggingModule instanceof WatermarkModule wm) { wm.x = nx; wm.y = ny; return true; }
            if (aether$draggingModule instanceof CoordsModule cm) { cm.x = nx; cm.y = ny; return true; }
            if (aether$draggingModule instanceof TargetHudModule th) { th.x = nx; th.y = ny; return true; }
            if (aether$draggingModule instanceof KeystrokesModule ks) { ks.x = nx; ks.y = ny; return true; }
            if (aether$draggingModule instanceof PotionHudModule ph) { ph.x = nx; ph.y = ny; return true; }
            if (aether$draggingModule instanceof ArmorHudModule ah) { ah.x = nx; ah.y = ny; return true; }
            if (aether$draggingModule instanceof FTHelperModule ft) { ft.x = nx; ft.y = ny; return true; }
            if (aether$draggingModule instanceof EventsModule ev) { ev.x = nx; ev.y = ny; return true; }
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && aether$draggingModule != null) {
            aether$draggingModule = null;
            if (AetherVisuals.getInstance().getConfigManager() != null) {
                AetherVisuals.getInstance().getConfigManager().saveConfig("default");
            }
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Unique
    private boolean aether$isHovered(double mouseX, double mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }
            }
