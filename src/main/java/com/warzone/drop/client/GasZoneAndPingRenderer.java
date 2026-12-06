package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Рендерит в 3D мире:
 * 1. Высокую полупрозрачную стену ядовито-зелёного газа по периметру безопасной зоны (Warzone)
 *    + тонкое жёлтое кольцо следующего безопасного круга на земле.
 * 2. Светящиеся 3D тактические метки (Ping) с вертикальным лучом-маяком для отряда.
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class GasZoneAndPingRenderer {

    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        if (!ClientDropState.zoneActive && ClientDropState.ACTIVE_PINGS.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        float time = mc.player.tickCount + event.getPartialTick();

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

        // 1. СТЕНА ЗЕЛЁНОГО ГАЗА ЗОНЫ (цилиндр высотой 320 блоков с пульсацией и плотной нижней дымкой)
        if (ClientDropState.zoneActive && ClientDropState.zoneCurrentRadius > 0.5F) {
            double cx = ClientDropState.zoneCenterX;
            double cz = ClientDropState.zoneCenterZ;
            float r = ClientDropState.zoneCurrentRadius;
            float yBot = (float) Math.max(mc.level.getMinBuildHeight(), mc.player.getY() - 90.0);
            float yMid = (float) (mc.player.getY() + 35.0);
            float yTop = (float) Math.min(mc.level.getMaxBuildHeight() + 80, mc.player.getY() + 190.0);

            int segs = 72;
            for (int i = 0; i < segs; i++) {
                double a1 = 2.0 * Math.PI * i / segs;
                double a2 = 2.0 * Math.PI * (i + 1) / segs;

                float x1 = (float) (cx + Math.cos(a1) * r);
                float z1 = (float) (cz + Math.sin(a1) * r);
                float x2 = (float) (cx + Math.cos(a2) * r);
                float z2 = (float) (cz + Math.sin(a2) * r);

                float wave = 0.06F * Mth.sin(time * 0.08F + i * 0.45F);
                float aBot = 0.44F + wave;
                float aMid = 0.30F + wave * 0.6F;

                // Нижняя плотная ядовито-зелёная стена газа
                buf.vertex(m, x1, yBot, z1).color(0.14F, 0.86F, 0.22F, aBot).endVertex();
                buf.vertex(m, x2, yBot, z2).color(0.14F, 0.86F, 0.22F, aBot).endVertex();
                buf.vertex(m, x2, yMid, z2).color(0.28F, 0.94F, 0.28F, aMid).endVertex();
                buf.vertex(m, x1, yMid, z1).color(0.28F, 0.94F, 0.28F, aMid).endVertex();

                // Верхний растворяющийся шлейф газа к облакам
                buf.vertex(m, x1, yMid, z1).color(0.28F, 0.94F, 0.28F, aMid).endVertex();
                buf.vertex(m, x2, yMid, z2).color(0.28F, 0.94F, 0.28F, aMid).endVertex();
                buf.vertex(m, x2, yTop, z2).color(0.45F, 0.96F, 0.32F, 0.04F).endVertex();
                buf.vertex(m, x1, yTop, z1).color(0.45F, 0.96F, 0.32F, 0.04F).endVertex();
            }

            // Тонкое белое кольцо следующего безопасного круга (если он меньше текущего)
            float tr = ClientDropState.zoneTargetRadius;
            if (tr > 1.0F && tr < r - 1.5F) {
                float ringY = (float) (mc.player.getY() + 0.5);
                for (int i = 0; i < segs; i++) {
                    double a1 = 2.0 * Math.PI * i / segs;
                    double a2 = 2.0 * Math.PI * (i + 1) / segs;
                    float x1 = (float) (cx + Math.cos(a1) * tr);
                    float z1 = (float) (cz + Math.sin(a1) * tr);
                    float x2 = (float) (cx + Math.cos(a2) * tr);
                    float z2 = (float) (cz + Math.sin(a2) * tr);

                    buf.vertex(m, x1, ringY, z1).color(1.0F, 1.0F, 1.0F, 0.55F).endVertex();
                    buf.vertex(m, x2, ringY, z2).color(1.0F, 1.0F, 1.0F, 0.55F).endVertex();
                    buf.vertex(m, x2, ringY + 2.2F, z2).color(1.0F, 1.0F, 1.0F, 0.05F).endVertex();
                    buf.vertex(m, x1, ringY + 2.2F, z1).color(1.0F, 1.0F, 1.0F, 0.05F).endVertex();
                }
            }
        }

        // 2. ТАКТИЧЕСКИЕ 3D-МЕТКИ (PING) — вертикальный золотисто-бирюзовый луч-маяк
        for (ClientDropState.TacticalPing ping : ClientDropState.ACTIVE_PINGS) {
            float px = (float) ping.x;
            float py = (float) ping.y;
            float pz = (float) ping.z;
            float fade = Math.min(1.0F, ping.ticksLeft / 40.0F);
            float w = 0.22F;
            float h = 110.0F;

            // Крест из двух вертикальных светящихся лучей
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
