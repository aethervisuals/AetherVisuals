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
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class KillEffectModule extends Module {

    public final ModeSetting effectMode = new ModeSetting("Эффект", "Молния", "Молния", "Душа", "Взрыв", "Вихрь");
    private final Set<Integer> deadPlayers = new HashSet<>();
    private final List<DeathEffect> activeEffects = new ArrayList<>();
    private final Random random = new Random();

    private static class DeathEffect {
        final Vec3d pos;
        final String mode;
        final long startTime;
        final List<Vec3d> dirs = new ArrayList<>();

        DeathEffect(Vec3d pos, String mode, Random rand) {
            this.pos = pos;
            this.mode = mode;
            this.startTime = System.currentTimeMillis();
            for (int i = 0; i < 28; i++) {
                dirs.add(new Vec3d(
                    (rand.nextDouble() - 0.5) * 2.4,
                    rand.nextDouble() * 1.9 + 0.35,
                    (rand.nextDouble() - 0.5) * 2.4
                ));
            }
        }
    }

    public KillEffectModule() {
        super("KillEffect", "Эффект при смерти соперника (Молния, Душа, Взрыв, Вихрь)", Category.VISUALS);
        setEnabled(true);
    }

    @Override
    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player == mc.player) continue;
            if (!player.isAlive() || player.getHealth() <= 0.0f) {
                if (!deadPlayers.contains(player.getId())) {
                    deadPlayers.add(player.getId());
                    triggerKillEffect(mc, player.getPos());
                }
            } else {
                deadPlayers.remove(player.getId());
            }
        }
    }

    private void triggerKillEffect(MinecraftClient mc, Vec3d pos) {
        String mode = effectMode.getValue();
        if (mode.equals("Молния") && mc.world != null) {
            LightningEntity bolt = new LightningEntity(EntityType.LIGHTNING_BOLT, mc.world);
            bolt.refreshPositionAfterTeleport(pos.x, pos.y, pos.z);
            mc.world.addEntity(bolt);
            if (mc.player != null) {
                mc.player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.55f, 1.15f);
            }
        }
        activeEffects.add(new DeathEffect(pos, mode, random));
    }
        @Override
    public void onRender3D(MatrixStack matrices, float tickDelta) {
        if (activeEffects.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.gameRenderer == null || mc.gameRenderer.getCamera() == null) return;

        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        long now = System.currentTimeMillis();

        int c1 = Render2D.ACCENT_PURPLE;
        float r = ((c1 >> 16) & 0xFF) / 255.0f;
        float g = ((c1 >> 8) & 0xFF) / 255.0f;
        float b = (c1 & 0xFF) / 255.0f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        Tessellator tess = Tessellator.getInstance();
        Iterator<DeathEffect> it = activeEffects.iterator();

        while (it.hasNext()) {
            DeathEffect eff = it.next();
            float progress = (now - eff.startTime) / 1450.0f;
            if (progress >= 1.0f) {
                it.remove();
                continue;
            }

            float alpha = 1.0f - progress;
            matrices.push();
            matrices.translate(eff.pos.x - cam.x, eff.pos.y - cam.y, eff.pos.z - cam.z);
            Matrix4f m = matrices.peek().getPositionMatrix();

            if (eff.mode.equals("Душа")) {
                float liftY = progress * 3.4f;
                float radius = 0.55f + progress * 0.4f;
                BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
                for (int i = 0; i <= 36; i++) {
                    double a = (Math.PI * 2.0 * i) / 36;
                    float cos = (float) Math.cos(a) * radius;
                    float sin = (float) Math.sin(a) * radius;
                    buf.vertex(m, cos, liftY + 0.16f, sin).color(r, g, b, alpha);
                    buf.vertex(m, cos * 0.82f, liftY - 0.16f, sin * 0.82f).color(1.0f, 1.0f, 1.0f, alpha * 0.35f);
                }
                BuiltBuffer built = buf.endNullable();
                if (built != null) BufferRenderer.drawWithGlobalProgram(built);

            } else if (eff.mode.equals("Взрыв") || eff.mode.equals("Молния")) {
                BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
                for (Vec3d d : eff.dirs) {
                    float px = (float) (d.x * progress * 1.7f);
                    float py = (float) (d.y * progress * 1.5f - 0.85f * progress * progress);
                    float pz = (float) (d.z * progress * 1.7f);
                    float s = 0.085f * alpha;
                    buf.vertex(m, px, py + s, pz).color(r, g, b, alpha);
                    buf.vertex(m, px - s, py, pz).color(1.0f, 1.0f, 1.0f, alpha);
                    buf.vertex(m, px + s, py, pz + s).color(r, g, b, alpha);
                }
                BuiltBuffer built = buf.endNullable();
                if (built != null) BufferRenderer.drawWithGlobalProgram(built);

            } else if (eff.mode.equals("Вихрь")) {
                BufferBuilder buf = tess.begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
                float maxR = (1.0f - progress) * 1.5f;
                for (int i = 0; i <= 54; i++) {
                    float t = (float) i / 54;
                    double a = t * Math.PI * 6.5 + progress * 11.0;
                    float curR = maxR * (1.0f - t * 0.4f);
                    buf.vertex(m, (float) Math.cos(a) * curR, t * 2.6f, (float) Math.sin(a) * curR).color(r, g, b, alpha);
                }
                BuiltBuffer built = buf.endNullable();
                if (built != null) BufferRenderer.drawWithGlobalProgram(built);
            }

            matrices.pop();
        }

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}
