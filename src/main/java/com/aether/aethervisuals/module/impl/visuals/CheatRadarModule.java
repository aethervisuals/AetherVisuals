package com.aether.aethervisuals.module.impl.visuals;

import com.aether.aethervisuals.module.Category;
import com.aether.aethervisuals.module.Module;
import com.aether.aethervisuals.util.render.Render2D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CheatRadarModule extends Module {

    private static final Map<UUID, Double> suspicionMap = new HashMap<>();
    private static final Map<UUID, Integer> airTicksMap = new HashMap<>();
    private static final Map<UUID, Float> lastYawMap = new HashMap<>();

    public CheatRadarModule() {
        super("CheatRadar", "Точно определяет софт по движению и ударам (только реальные игроки)", Category.VISUALS);
        setEnabled(true);
    }

    private boolean isRealPlayer(MinecraftClient mc, PlayerEntity player) {
        if (player == null || player == mc.player || !player.isAlive()) return false;
        if (mc.getNetworkHandler() == null) return false;
        PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(player.getUuid());
        if (entry == null) return false;
        String name = player.getName().getString();
        return name != null && !name.isEmpty() && !name.startsWith("CIT-") && !name.contains("§");
    }

    @Override
    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        for (PlayerEntity target : mc.world.getPlayers()) {
            if (!isRealPlayer(mc, target)) continue;

            UUID id = target.getUuid();
            double sus = suspicionMap.getOrDefault(id, 0.0);

            // 1. Проверка на Fly / Hover (исключая откидывание от ударов hurtTime > 0, элитры и воду)
            boolean inAir = !target.isOnGround() && !target.isTouchingWater() && !target.isInLava()
                    && !target.isGliding() && !target.isClimbing() && !target.getAbilities().flying
                    && target.hurtTime == 0;

            if (inAir) {
                int airTicks = airTicksMap.getOrDefault(id, 0) + 1;
                airTicksMap.put(id, airTicks);
                double dy = target.getY() - target.prevY;
                double dx = target.getX() - target.prevX;
                double dz = target.getZ() - target.prevZ;
                double horiz = Math.sqrt(dx * dx + dz * dz);

                if (airTicks > 26 && dy >= -0.015) sus += 2.6;
                if (airTicks > 14 && horiz > 0.72) sus += 2.2;
            } else {
                airTicksMap.put(id, 0);
            }

            // 2. Проверка на KillAura / AimBot / Reach (по реальному попаданию hurtTime == 9)
            float prevYaw = lastYawMap.getOrDefault(id, target.getYaw());
            float yawDiff = Math.abs(MathHelper.wrapDegrees(target.getYaw() - prevYaw));
            lastYawMap.put(id, target.getYaw());

            if (target.handSwinging && target.handSwingTicks == 1) {
                PlayerEntity victim = findDamagedVictim(mc, target);
                if (victim != null) {
                    double angleOff = getAngleToTarget(target, victim);
                    double dist = target.distanceTo(victim);

                    if (angleOff > 105.0) sus += 18.0;      // Удар спиной
                    else if (angleOff > 68.0) sus += 9.5;   // Удар боком
                    if (dist > 3.65) sus += 11.0;           // Увеличенная дистанция (Reach)
                    if (yawDiff > 95.0f) sus += 8.5;        // Резкий разворот в момент удара
                }
            }

            suspicionMap.put(id, MathHelper.clamp(sus - 0.12, 0.0, 100.0));
        }
    }

    @Override
    public void onRender3D(MatrixStack matrices, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || mc.gameRenderer == null || mc.gameRenderer.getCamera() == null) return;

        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();

        for (PlayerEntity target : mc.world.getPlayers()) {
            if (!isRealPlayer(mc, target) || target.isInvisible()) continue;

            int percent = getSuspicionPercent(target.getUuid());
            String status;
            int color;
            if (percent >= 60) {
                status = "[SOFT " + percent + "%]";
                color = 0xFFFF4D4D;
            } else if (percent >= 22) {
                status = "[SUS " + percent + "%]";
                color = 0xFFFFD166;
            } else {
                status = "[LEGIT " + percent + "%]";
                color = 0xFF6EE7B7;
            }

            double tx = MathHelper.lerp(tickDelta, target.lastRenderX, target.getX()) - cam.x;
            double ty = MathHelper.lerp(tickDelta, target.lastRenderY, target.getY()) - cam.y + target.getHeight() + 0.56;
            double tz = MathHelper.lerp(tickDelta, target.lastRenderZ, target.getZ()) - cam.z;

            matrices.push();
            matrices.translate(tx, ty, tz);
            matrices.multiply(mc.gameRenderer.getCamera().getRotation());
            matrices.scale(0.023f, -0.023f, 0.023f);

            Matrix4f matrix = matrices.peek().getPositionMatrix();
            mc.textRenderer.draw(Render2D.styledText(status), -Render2D.getCustomWidth(mc.textRenderer, status) / 2.0f, 0.0f,
                    color, false, matrix, immediate, TextRenderer.TextLayerType.SEE_THROUGH, 0x88000000, 15728880);
            matrices.pop();
        }
        immediate.draw();
    }

    private PlayerEntity findDamagedVictim(MinecraftClient mc, PlayerEntity attacker) {
        PlayerEntity best = null;
        double bestDist = 5.2;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == attacker || !p.isAlive()) continue;
            double d = attacker.distanceTo(p);
            if (d < bestDist && p.hurtTime >= 8) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    private double getAngleToTarget(PlayerEntity attacker, PlayerEntity victim) {
        Vec3d look = attacker.getRotationVec(1.0f).normalize();
        Vec3d toVictim = victim.getPos().add(0, victim.getHeight() * 0.5, 0).subtract(attacker.getEyePos()).normalize();
        return Math.toDegrees(Math.acos(MathHelper.clamp(look.dotProduct(toVictim), -1.0, 1.0)));
    }

    public static int getSuspicionPercent(UUID uuid) {
        return (int) Math.round(suspicionMap.getOrDefault(uuid, 0.0));
    }
}
