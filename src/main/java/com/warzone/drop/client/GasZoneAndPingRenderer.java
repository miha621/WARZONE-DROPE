package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.entity.GasMissileEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Объёмная дымчатая 3D-зона зелёного газа (как клубящийся токсичный дым в Warzone)
 * с идеально плавным сужением каждый кадр + 3D тактические метки (Ping).
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class GasZoneAndPingRenderer {

    // Спавним густые клубы зелёного и тёмного дыма вдоль ближайшей к игроку дуги газовой стены!
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !ClientDropState.zoneActive) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        float r = ClientDropState.zoneCurrentRadius;
        if (r < 1.0F) return;

        double dx = mc.player.getX() - ClientDropState.zoneCenterX;
        double dz = mc.player.getZ() - ClientDropState.zoneCenterZ;
        double playerAngle = Math.atan2(dz, dx);
        double distFromEdge = Math.abs(Math.hypot(dx, dz) - r);

        if (distFromEdge < 85.0) {
            double arcSpread = Math.min(Math.PI, 45.0 / Math.max(12.0, r));
            for (int i = 0; i < 6; i++) {
                double a = playerAngle + (mc.level.random.nextDouble() - 0.5) * 2.0 * arcSpread;
                double radialJitter = mc.level.random.nextDouble() * 5.5;
                double px = ClientDropState.zoneCenterX + Math.cos(a) * (r + radialJitter);
                double pz = ClientDropState.zoneCenterZ + Math.sin(a) * (r + radialJitter);
                double py = mc.player.getY() - 3.0 + mc.level.random.nextDouble() * 18.0;

                if (i % 2 == 0) {
                    mc.level.addParticle(GasMissileEntity.TOXIC_GREEN, px, py, pz, 0.0, 0.04, 0.0);
                } else {
                    mc.level.addParticle(GasMissileEntity.TOXIC_YELLOW, px, py, pz, 0.0, 0.03, 0.0);
                }
                if (i == 0) {
                    mc.level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, py, pz, 0.0, 0.035, 0.0);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        if (!ClientDropState.zoneActive && ClientDropState.ACTIVE_PINGS.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        float pt = event.getPartialTick();
        float time = mc.player.tickCount + pt;

        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        Matrix4f m = poseStack.last().pose();

        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        // 1. ОБЪЁМНАЯ МНОГОСЛОЙНАЯ ДЫМЧАТАЯ СТЕНА ГАЗА (3 волнистых полупрозрачных слоя!)
        if (ClientDropState.zoneActive) {
            float r = ClientDropState.getInterpolatedZoneRadius(pt);
            if (r > 0.3F) {
                double cx = ClientDropState.zoneCenterX;
                double cz = ClientDropState.zoneCenterZ;
                float yBot = (float) Math.max(mc.level.getMinBuildHeight(), mc.player.getY() - 80.0);
                float yLow = (float) (mc.player.getY() + 10.0);
                float yMid = (float) (mc.player.getY() + 48.0);
                float yTop = (float) Math.min(mc.level.getMaxBuildHeight() + 90, mc.player.getY() + 185.0);

                // Слой 1 (внутренний светящийся контур дыма), Слой 2 (основная густая завеса), Слой 3 (внешний тёмный шлейф)
                float[] layerOffsets = {0.0F, 2.6F, 6.2F};
                float[] layerSpeeds  = {0.045F, -0.032F, 0.022F};
                float[] layerAlpha   = {0.34F, 0.28F, 0.22F};
                float[][] layerColor = {
                        {0.26F, 0.96F, 0.30F},
                        {0.16F, 0.78F, 0.22F},
                        {0.09F, 0.52F, 0.16F}
                };

                int segs = 84;
                for (int layer = 0; layer < 3; layer++) {
                    float baseR = r + layerOffsets[layer];
                    float spd = layerSpeeds[layer];
                    float aBase = layerAlpha[layer];
                    float cr = layerColor[layer][0], cg = layerColor[layer][1], cb = layerColor[layer][2];

                    for (int i = 0; i < segs; i++) {
                        double a1 = 2.0 * Math.PI * i / segs;
                        double a2 = 2.0 * Math.PI * (i + 1) / segs;

                        // Органическое «дыхание» и клубление дыма в 3D пространстве
                        float billow1 = Mth.sin(time * spd * 1.4F + i * 0.55F + layer * 2.1F) * (0.95F + layer * 0.55F);
                        float billow2 = Mth.sin(time * spd * 1.4F + (i + 1) * 0.55F + layer * 2.1F) * (0.95F + layer * 0.55F);
                        float swirl1 = Mth.cos(time * spd * 0.9F - i * 0.35F + layer) * 1.25F;
                        float swirl2 = Mth.cos(time * spd * 0.9F - (i + 1) * 0.35F + layer) * 1.25F;

                        float r1Bot = baseR + billow1;
                        float r2Bot = baseR + billow2;
                        float r1Mid = baseR + billow1 * 0.7F + swirl1;
                        float r2Mid = baseR + billow2 * 0.7F + swirl2;

                        float x1b = (float) (cx + Math.cos(a1) * r1Bot), z1b = (float) (cz + Math.sin(a1) * r1Bot);
                        float x2b = (float) (cx + Math.cos(a2) * r2Bot), z2b = (float) (cz + Math.sin(a2) * r2Bot);
                        float x1m = (float) (cx + Math.cos(a1) * r1Mid), z1m = (float) (cz + Math.sin(a1) * r1Mid);
                        float x2m = (float) (cx + Math.cos(a2) * r2Mid), z2m = (float) (cz + Math.sin(a2) * r2Mid);

                        // Неравномерная «облачная» прозрачность сегментов дыма
                        float puff1 = 0.72F + 0.28F * Mth.sin(time * 0.06F + i * 0.8F + layer * 1.7F);
                        float puff2 = 0.72F + 0.28F * Mth.sin(time * 0.06F + (i + 1) * 0.8F + layer * 1.7F);

                        // Нижний плотный клубящийся ярус дыма
                        buf.vertex(m, x1b, yBot, z1b).color(cr * 0.8F, cg * 0.85F, cb * 0.8F, aBase * 1.25F * puff1).endVertex();
                        buf.vertex(m, x2b, yBot, z2b).color(cr * 0.8F, cg * 0.85F, cb * 0.8F, aBase * 1.25F * puff2).endVertex();
                        buf.vertex(m, x2m, yLow, z2m).color(cr, cg, cb, aBase * 1.05F * puff2).endVertex();
                        buf.vertex(m, x1m, yLow, z1m).color(cr, cg, cb, aBase * 1.05F * puff1).endVertex();

                        // Средний перетекающий ярус
                        buf.vertex(m, x1m, yLow, z1m).color(cr, cg, cb, aBase * 1.05F * puff1).endVertex();
                        buf.vertex(m, x2m, yLow, z2m).color(cr, cg, cb, aBase * 1.05F * puff2).endVertex();
                        buf.vertex(m, x2b, yMid, z2b).color(cr * 1.1F, cg, cb * 1.05F, aBase * 0.72F * puff2).endVertex();
                        buf.vertex(m, x1b, yMid, z1b).color(cr * 1.1F, cg, cb * 1.05F, aBase * 0.72F * puff1).endVertex();

                        // Верхний рассеивающийся дымовой шлейф к небу
                        buf.vertex(m, x1b, yMid, z1b).color(cr * 1.1F, cg, cb * 1.05F, aBase * 0.72F * puff1).endVertex();
                        buf.vertex(m, x2b, yMid, z2b).color(cr * 1.1F, cg, cb * 1.05F, aBase * 0.72F * puff2).endVertex();
                        buf.vertex(m, x2m, yTop, z2m).color(cr * 1.2F, cg, cb * 1.1F, 0.02F).endVertex();
                        buf.vertex(m, x1m, yTop, z1m).color(cr * 1.2F, cg, cb * 1.1F, 0.02F).endVertex();
                    }
                }

                // Тонкое белое кольцо следующего безопасного круга
                float tr = ClientDropState.zoneTargetRadius;
                if (tr > 1.0F && tr < r - 1.5F) {
                    float ringY = (float) (mc.player.getY() + 0.45);
                    for (int i = 0; i < segs; i++) {
                        double a1 = 2.0 * Math.PI * i / segs;
                        double a2 = 2.0 * Math.PI * (i + 1) / segs;
                        float x1 = (float) (cx + Math.cos(a1) * tr), z1 = (float) (cz + Math.sin(a1) * tr);
                        float x2 = (float) (cx + Math.cos(a2) * tr), z2 = (float) (cz + Math.sin(a2) * tr);
                        buf.vertex(m, x1, ringY, z1).color(1.0F, 1.0F, 1.0F, 0.52F).endVertex();
                        buf.vertex(m, x2, ringY, z2).color(1.0F, 1.0F, 1.0F, 0.52F).endVertex();
                        buf.vertex(m, x2, ringY + 2.0F, z2).color(1.0F, 1.0F, 1.0F, 0.04F).endVertex();
                        buf.vertex(m, x1, ringY + 2.0F, z1).color(1.0F, 1.0F, 1.0F, 0.04F).endVertex();
                    }
                }
            }
        }

        // 2. ТАКТИЧЕСКИЕ 3D-МЕТКИ (PING)
        for (ClientDropState.TacticalPing ping : ClientDropState.ACTIVE_PINGS) {
            float px = (float) ping.x, py = (float) ping.y, pz = (float) ping.z;
            float fade = Math.min(1.0F, ping.ticksLeft / 40.0F);
            float w = 0.22F, h = 110.0F;
            buf.vertex(m, px - w, py, pz).color(0.20F, 0.92F, 1.0F, 0.72F * fade).endVertex();
            buf.vertex(m, px + w, py, pz).color(0.20F, 0.92F, 1.0F, 0.72F * fade).endVertex();
            buf.vertex(m, px + w * 0.5F, py + h, pz).color(0.95F, 0.85F, 0.25F, 0.04F).endVertex();
            buf.vertex(m, px - w * 0.5F, py + h, pz).color(0.95F, 0.85F, 0.25F, 0.04F).endVertex();

            buf.vertex(m, px, py, pz - w).color(0.20F, 0.92F, 1.0F, 0.72F * fade).endVertex();
            buf.vertex(m, px, py, pz + w).color(0.20F, 0.92F, 1.0F, 0.72F * fade).endVertex();
            buf.vertex(m, px, py + h, pz + w * 0.5F).color(0.95F, 0.85F, 0.25F, 0.04F).endVertex();
            buf.vertex(m, px, py + h, pz - w * 0.5F).color(0.95F, 0.85F, 0.25F, 0.04F).endVertex();
        }

        tess.end();

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        poseStack.popPose();
    }
}
