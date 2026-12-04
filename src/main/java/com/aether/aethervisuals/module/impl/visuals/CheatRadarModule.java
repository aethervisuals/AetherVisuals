package com.aether.aethervisuals.module.impl.visuals;

import com.aether.aethervisuals.module.Category;
import com.aether.aethervisuals.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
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
        super("CheatRadar", "Показывает % подозрения на читы над ником (полёт, удары спиной)", Category.VISUALS);
        setEnabled(true);
    }

    @Override
    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        for (PlayerEntity target : mc.world.getPlayers()) {
            if (target == mc.player || !target.isAlive()) continue;

            UUID id = target.getUuid();
            double sus = suspicionMap.getOrDefault(id, 0.0);

            boolean inAir = !target.isOnGround() && !target.isTouchingWater() && !target.isInLava()
                    && !target.isGliding() && !target.isClimbing() && !target.getAbilities().flying;

            if (inAir) {
                int airTicks = airTicksMap.getOrDefault(id, 0) + 1;
                airTicksMap.put(id, airTicks);
                double dy = target.getY() - target.prevY;
                double dx = target.getX() - target.prevX;
                double dz = target.getZ() - target.prevZ;
                if (airTicks > 24 && dy >= -0.02) sus += 2.2;
                if (airTicks > 12 && Math.sqrt(dx * dx + dz * dz) > 0.68) sus += 1.8;
            } else {
                airTicksMap.put(id, 0);
            }

            float prevYaw = lastYawMap.getOrDefault(id, target.getYaw());
            float yawDiff = Math.abs(MathHelper.wrapDegrees(target.getYaw() - prevYaw));
            lastYawMap.put(id, target.getYaw());

            if (target.handSwinging && target.handSwingTicks == 1) {
                PlayerEntity nearest = findNearestVictim(mc, target);
                if (nearest != null) {
                    double angleOff = getAngleToTarget(target, nearest);
                    if (angleOff > 75.0) sus += (angleOff > 115.0) ? 14.0 : 7.5;
                    if (yawDiff > 110.0f) sus += 8.0;
                }
            }

            suspicionMap.put(id, MathHelper.clamp(sus - 0.15, 0.0, 100.0));
        }
    }

    @Override
    public void onRender3D(MatrixStack matrices, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || mc.gameRenderer == null || mc.gameRenderer.getCamera() == null) return;

        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();

        for (PlayerEntity target : mc.world.getPlayers()) {
            if (target == mc.player || !target.isAlive() || target.isInvisible()) continue;

            int percent = getSuspicionPercent(target.getUuid());
            String label = "[SUS: " + percent + "%]";
            int color = (percent >= 60) ? 0xFFFF4D4D : (percent >= 25 ? 0xFFFFD166 : 0xFF6EE7B7);

            double tx = MathHelper.lerp(tickDelta, target.lastRenderX, target.getX()) - cam.x;
            double ty = MathHelper.lerp(tickDelta, target.lastRenderY, target.getY()) - cam.y + target.getHeight() + 0.58;
            double tz = MathHelper.lerp(tickDelta, target.lastRenderZ, target.getZ()) - cam.z;

            matrices.push();
            matrices.translate(tx, ty, tz);
            matrices.multiply(mc.gameRenderer.getCamera().getRotation());
            matrices.scale(0.024f, -0.024f, 0.024f);

            Matrix4f matrix = matrices.peek().getPositionMatrix();
            mc.textRenderer.draw(label, -mc.textRenderer.getWidth(label) / 2.0f, 0.0f, color, false,
                    matrix, immediate, TextRenderer.TextLayerType.SEE_THROUGH, 0x88000000, 15728880);
            matrices.pop();
        }
        immediate.draw();
    }

    private PlayerEntity findNearestVictim(MinecraftClient mc, PlayerEntity attacker) {
        PlayerEntity best = null;
        double bestDist = 4.6;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == attacker || !p.isAlive()) continue;
            double d = attacker.distanceTo(p);
            if (d < bestDist) { bestDist = d; best = p; }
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
