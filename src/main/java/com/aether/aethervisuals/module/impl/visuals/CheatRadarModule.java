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

            int color;
            if (percent >= 60) {
                color = 0xFFFF4D4D; // Красный (высокий риск)
            } else if (percent >= 25) {
                color = 0xFFFFD166; // Жёлтый (подозрительно)
            } else {
                color = 0xFF6EE7B7; // Мятно-зелёный (чисто)
            }

            double tx = MathHelper.lerp(tickDelta, target.lastRenderX, target.getX()) - cam.x;
            double ty = MathHelper.lerp(tickDelta, target.lastRenderY, target.getY()) - cam.y + target.getHeight() + 0.58;
            double tz = MathHelper.lerp(tickDelta, target.lastRenderZ, target.getZ()) - cam.z;

            matrices.push();
            matrices.translate(tx, ty, tz);
            matrices.multiply(mc.gameRenderer.getCamera().getRotation());
            float scale = 0.024f;
            matrices.scale(scale, -scale, scale);

            Matrix4f matrix = matrices.peek().getPositionMatrix();
            float xOffset = -mc.textRenderer.getWidth(label) / 2.0f;

            mc.textRenderer.draw(
                label,
                xOffset,
                0.0f,
                color,
                false,
                matrix,
                immediate,
                TextRenderer.TextLayerType.SEE_THROUGH,
                0x88000000,
                15728880
            );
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
            if (d < bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    private double getAngleToTarget(PlayerEntity attacker, PlayerEntity victim) {
        Vec3d look = attacker.getRotationVec(1.0f).normalize();
        Vec3d toVictim = victim.getPos().add(0, victim.getHeight() * 0.5, 0)
                .subtract(attacker.getEyePos()).normalize();
        double dot = MathHelper.clamp(look.dotProduct(toVictim), -1.0, 1.0);
        return Math.toDegrees(Math.acos(dot));
    }

    public static int getSuspicionPercent(UUID uuid) {
        return (int) Math.round(suspicionMap.getOrDefault(uuid, 0.0));
    }
}
