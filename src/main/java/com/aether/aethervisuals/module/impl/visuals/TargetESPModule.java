package com.aether.aethervisuals.module.impl.visuals;

import com.aether.aethervisuals.module.Category;
import com.aether.aethervisuals.module.Module;
import com.aether.aethervisuals.module.settings.ModeSetting;
import com.aether.aethervisuals.util.render.Render2D;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class TargetESPModule extends Module {

    public final ModeSetting mode = new ModeSetting("Режим", "Кольцо", "Кольцо", "Цепи", "Ромбы", "Квадрат");
    private LivingEntity lastTarget;
    private long lastTargetTime;

    public TargetESPModule() {
        super("TargetESP", "Красивый 3D-эффект вокруг цели (ПКМ для смены режима)", Category.VISUALS);
        setEnabled(true);
    }

    @Override
    public void onRender3D(MatrixStack matrices, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.gameRenderer == null || mc.gameRenderer.getCamera() == null) return;

        LivingEntity target = null;
        if (mc.targetedEntity instanceof LivingEntity living && living.isAlive()) {
            target = living;
            lastTarget = living;
            lastTargetTime = System.currentTimeMillis();
        } else if (lastTarget != null && lastTarget.isAlive() && System.currentTimeMillis() - lastTargetTime < 2500) {
            target = lastTarget;
        }

        if (target == null) return;

        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        double tx = MathHelper.lerp(tickDelta, target.lastRenderX, target.getX()) - cam.x;
        double ty = MathHelper.lerp(tickDelta, target.lastRenderY, target.getY()) - cam.y;
        double tz = MathHelper.lerp(tickDelta, target.lastRenderZ, target.getZ()) - cam.z;
        float h = target.getHeight();
        float r = Math.max(0.55f, target.getWidth() * 0.88f);

        float time = (System.currentTimeMillis() % 3000L) / 3000.0f;
        float angle = (float) (time * Math.PI * 2.0);

        int c1 = Render2D.ACCENT_PURPLE;
        int c2 = Render2D.ACCENT_CYAN;
        float r1 = ((c1 >> 16) & 0xFF) / 255.0f, g1 = ((c1 >> 8) & 0xFF) / 255.0f, b1 = (c1 & 0xFF) / 255.0f;
        float r2 = ((c2 >> 16) & 0xFF) / 255.0f, g2 = ((c2 >> 8) & 0xFF) / 255.0f, b2 = (c2 & 0xFF) / 255.0f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        matrices.push();
        matrices.translate(tx, ty, tz);
        Matrix4f m = matrices.peek().getPositionMatrix();

        Tessellator tess = Tessellator.getInstance();
        String current = mode.getValue();

        if (current.equals("Кольцо")) {
            float yOffset = (float) ((Math.sin(angle) * 0.5 + 0.5) * h);
            BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
            for (int i = 0; i <= 48; i++) {
                double a = (Math.PI * 2.0 * i) / 48;
                float cos = (float) Math.cos(a);
                float sin = (float) Math.sin(a);
                buf.vertex(m, cos * r, yOffset + 0.08f, sin * r).color(r1, g1, b1, 0.85f);
                buf.vertex(m, cos * (r - 0.14f), yOffset - 0.08f, sin * (r - 0.14f)).color(r2, g2, b2, 0.15f);
            }
            BuiltBuffer built = buf.endNullable();
            if (built != null) BufferRenderer.drawWithGlobalProgram(built);
                    } else if (current.equals("Цепи")) {
            // Объёмные неоновые спиральные цепи (Shackles) + свечение и искры
            float chainR = r + 0.14f;
            float cr = (Render2D.currentThemeIndex == 0) ? 0.92f : r1;
            float cg = (Render2D.currentThemeIndex == 0) ? 0.42f : g1;
            float cb = (Render2D.currentThemeIndex == 0) ? 0.95f : b1;

            // 1. Внешнее мягкое неоновое свечение (Glow-лента)
            BufferBuilder glowBuf = tess.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
            int steps = 72;
            for (int i = 0; i <= steps; i++) {
                float t = (float) i / steps;
                double a = t * Math.PI * 3.5 + angle;
                float yPos = h * (0.12f + t * 0.78f) + (float) Math.sin(t * 6.0 + angle * 2.0) * 0.06f;
                float cos = (float) Math.cos(a);
                float sin = (float) Math.sin(a);
                glowBuf.vertex(m, cos * chainR, yPos + 0.11f, sin * chainR).color(cr, cg, cb, 0.0f);
                glowBuf.vertex(m, cos * chainR, yPos, sin * chainR).color(cr, cg, cb, 0.48f);
                glowBuf.vertex(m, cos * chainR, yPos - 0.11f, sin * chainR).color(cr, cg, cb, 0.0f);
            }
            BuiltBuffer glowBuilt = glowBuf.endNullable();
            if (glowBuilt != null) BufferRenderer.drawWithGlobalProgram(glowBuilt);

            // 2. Звенья цепи с яркой белой сердцевиной
            BufferBuilder linkBuf = tess.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            int links = 22;
            for (int i = 0; i < links; i++) {
                float t = (float) i / links;
                double a = t * Math.PI * 3.5 + angle;
                float yPos = h * (0.12f + t * 0.78f) + (float) Math.sin(t * 6.0 + angle * 2.0) * 0.06f;
                float cx = (float) Math.cos(a) * chainR;
                float cz = (float) Math.sin(a) * chainR;

                // Чередование горизонтальных и вертикальных звеньев цепи
                float linkW = (i % 2 == 0) ? 0.09f : 0.045f;
                float linkH = (i % 2 == 0) ? 0.045f : 0.09f;

                drawChainLink(linkBuf, m, cx, yPos, cz, (float) a, linkW + 0.03f, linkH + 0.03f, cr, cg, cb, 0.55f);
                drawChainLink(linkBuf, m, cx, yPos, cz, (float) a, linkW, linkH, 1.0f, 0.92f, 1.0f, 0.95f);

                // Мелкие искры на каждом 3-м звене
                if (i % 3 == 0) {
                    float sparkOff = (float) Math.sin(angle * 3.0 + i) * 0.12f;
                    drawDiamond(linkBuf, m, cx * 1.08f, yPos + sparkOff, cz * 1.08f, 0.035f, 1.0f, 1.0f, 1.0f, 0.9f);
                }
            }
            BuiltBuffer linkBuilt = linkBuf.endNullable();
            if (linkBuilt != null) BufferRenderer.drawWithGlobalProgram(linkBuilt);

        } else if (current.equals("Ромбы")) {
            BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
            for (int i = 0; i < 4; i++) {
                float a = angle + (float) (i * Math.PI / 2.0);
                float cx = (float) Math.cos(a) * (r + 0.15f);
                float cz = (float) Math.sin(a) * (r + 0.15f);
                float cy = h * 0.5f + (float) Math.sin(angle * 2 + i) * 0.25f;
                drawDiamond(buf, m, cx, cy, cz, 0.14f, r1, g1, b1, 0.9f);
            }
            BuiltBuffer built = buf.endNullable();
            if (built != null) BufferRenderer.drawWithGlobalProgram(built);

        } else {
            BufferBuilder buf = tess.begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
            for (int i = 0; i <= 4; i++) {
                double a = angle + (Math.PI * 2.0 * i) / 4;
                float px = (float) Math.cos(a) * (r + 0.15f);
                float pz = (float) Math.sin(a) * (r + 0.15f);
                buf.vertex(m, px, h * 0.5f, pz).color(r1, g1, b1, 0.95f);
            }
            BuiltBuffer built = buf.endNullable();
            if (built != null) BufferRenderer.drawWithGlobalProgram(built);
        }

        matrices.pop();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private void drawChainLink(BufferBuilder buf, Matrix4f m, float x, float y, float z, float yaw, float w, float h, float r, float g, float b, float a) {
        float tx = (float) -Math.sin(yaw) * w;
        float tz = (float) Math.cos(yaw) * w;
        buf.vertex(m, x - tx, y - h, z - tz).color(r, g, b, a);
        buf.vertex(m, x + tx, y - h, z + tz).color(r, g, b, a);
        buf.vertex(m, x + tx, y + h, z + tz).color(r, g, b, a);
        buf.vertex(m, x - tx, y + h, z - tz).color(r, g, b, a);
    }

    private void drawDiamond(BufferBuilder buf, Matrix4f m, float x, float y, float z, float s, float r, float g, float b, float a) {
        buf.vertex(m, x, y + s, z).color(r, g, b, a);
        buf.vertex(m, x - s, y, z).color(r, g, b, a * 0.8f);
        buf.vertex(m, x, y, z + s).color(r, g, b, a * 0.8f);

        buf.vertex(m, x, y - s, z).color(r, g, b, a);
        buf.vertex(m, x + s, y, z).color(r, g, b, a * 0.8f);
        buf.vertex(m, x, y, z - s).color(r, g, b, a * 0.8f);
    }
}
