package com.corvo.abilities.client;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.corvo.abilities.util.BlinkHelper;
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

@Mod.EventBusSubscriber(modid = CorvoAbilitiesMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class BlinkAimRenderer {

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (!ClientAbilityState.hasOutsiderMark || !ClientAbilityState.isAimingBlink) return;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        BlinkHelper.BlinkTarget target = BlinkHelper.findTarget(mc.level, mc.player);
        Vec3 pos = target.position();
        Vec3 camPos = event.getCamera().getPosition();

        // Плавное увеличение размера маркера на больших дистанциях (до 50 блоков), чтобы его всегда было чётко видно
        double dist = camPos.distanceTo(pos);
        float distScale = (float) Mth.clamp(1.0 + dist * 0.016, 1.0, 1.85);

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buf = tesselator.getBuilder();
        Matrix4f m = poseStack.last().pose();

        float time = (mc.player.tickCount + event.getPartialTick()) * 0.14F;
        float pulse = (0.46F + 0.05F * Mth.sin(time * 2.2F)) * distScale;

        // Цветовая индикация: ярко-бирюзовый (обычно), золотой (на блок/полублок/уступ), красный (заблокировано)
        float r, g, b;
        if (!target.isSafe()) {
            r = 1.00F; g = 0.22F; b = 0.22F;
        } else if (target.isLedgeVault()) {
            r = 1.00F; g = 0.84F; b = 0.22F;
        } else {
            r = 0.22F; g = 0.94F; b = 1.00F;
        }

        // 1. ЯРКАЯ ПОЛУПРОЗРАЧНАЯ ПЛОЩАДКА ПРИЗЕМЛЕНИЯ + СВЕТОВОЙ ЛУЧ-МАЯК (QUADS)
        int segments = 24;
        float beamHeight = 1.75F * Math.min(1.35F, distScale);
        float innerCoreR = 0.13F * distScale;
        float outerAuraR = 0.36F * distScale;

        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < segments; i++) {
            float a1 = (float) (2.0 * Math.PI * i / segments);
            float a2 = (float) (2.0 * Math.PI * (i + 1) / segments);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float c2 = Mth.cos(a2), s2 = Mth.sin(a2);

            // Светящийся диск на самой поверхности приземления (чётко показывает блок/полублок)
            buf.vertex(m, c1 * innerCoreR * 0.4F, 0.03F, s1 * innerCoreR * 0.4F).color(1.0F, 1.0F, 1.0F, 0.72F).endVertex();
            buf.vertex(m, c2 * innerCoreR * 0.4F, 0.03F, s2 * innerCoreR * 0.4F).color(1.0F, 1.0F, 1.0F, 0.72F).endVertex();
            buf.vertex(m, c2 * pulse, 0.03F, s2 * pulse).color(r, g, b, 0.36F).endVertex();
            buf.vertex(m, c1 * pulse, 0.03F, s1 * pulse).color(r, g, b, 0.36F).endVertex();

            // Яркий вертикальный стержень-маяк в центре (виден с 50 блоков на любом фоне)
            buf.vertex(m, c1 * innerCoreR, 0.04F, s1 * innerCoreR).color(1.0F, 1.0F, 1.0F, 0.58F).endVertex();
            buf.vertex(m, c2 * innerCoreR, 0.04F, s2 * innerCoreR).color(1.0F, 1.0F, 1.0F, 0.58F).endVertex();
            buf.vertex(m, c2 * innerCoreR * 0.45F, beamHeight, s2 * innerCoreR * 0.45F).color(r, g, b, 0.04F).endVertex();
            buf.vertex(m, c1 * innerCoreR * 0.45F, beamHeight, s1 * innerCoreR * 0.45F).color(r, g, b, 0.04F).endVertex();

            // Внешняя цветная аура-цилиндр
            buf.vertex(m, c1 * outerAuraR, 0.04F, s1 * outerAuraR).color(r, g, b, 0.28F).endVertex();
            buf.vertex(m, c2 * outerAuraR, 0.04F, s2 * outerAuraR).color(r, g, b, 0.28F).endVertex();
            buf.vertex(m, c2 * outerAuraR * 0.78F, beamHeight * 0.75F, s2 * outerAuraR * 0.78F).color(r, g, b, 0.02F).endVertex();
            buf.vertex(m, c1 * outerAuraR * 0.78F, beamHeight * 0.75F, s1 * outerAuraR * 0.78F).color(r, g, b, 0.02F).endVertex();
        }
        tesselator.end();

        // 2. КОНТРАСТНЫЕ ВРАЩАЮЩИЕСЯ КОЛЬЦА, КРЕСТ И СТРЕЛКИ УСТУПА (DEBUG_LINES)
        RenderSystem.lineWidth(3.2F);
        buf.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < segments; i++) {
            float a1 = (float) (2.0 * Math.PI * i / segments) + time;
            float a2 = (float) (2.0 * Math.PI * (i + 1) / segments) + time;

            // Нижнее яркое кольцо
            buf.vertex(m, Mth.cos(a1) * pulse, 0.06F, Mth.sin(a1) * pulse).color(r, g, b, 1.0F).endVertex();
            buf.vertex(m, Mth.cos(a2) * pulse, 0.06F, Mth.sin(a2) * pulse).color(r, g, b, 1.0F).endVertex();

            // Белое внутреннее кольцо для максимального контраста
            float rInner = pulse * 0.70F;
            buf.vertex(m, Mth.cos(-a1) * rInner, 0.07F, Mth.sin(-a1) * rInner).color(1.0F, 1.0F, 1.0F, 0.92F).endVertex();
            buf.vertex(m, Mth.cos(-a2) * rInner, 0.07F, Mth.sin(-a2) * rInner).color(1.0F, 1.0F, 1.0F, 0.92F).endVertex();

            // Среднее парящее кольцо на уровне пояса
            float rMid = pulse * 0.56F;
            buf.vertex(m, Mth.cos(-a1) * rMid, 0.95F, Mth.sin(-a1) * rMid).color(r, g, b, 0.88F).endVertex();
            buf.vertex(m, Mth.cos(-a2) * rMid, 0.95F, Mth.sin(-a2) * rMid).color(r, g, b, 0.88F).endVertex();
        }

        // Яркое перекрестие в центре точки приземления
        float cross = 0.28F * distScale;
        buf.vertex(m, -cross, 0.07F, 0.0F).color(1.0F, 1.0F, 1.0F, 0.98F).endVertex();
        buf.vertex(m,  cross, 0.07F, 0.0F).color(1.0F, 1.0F, 1.0F, 0.98F).endVertex();
        buf.vertex(m, 0.0F, 0.07F, -cross).color(1.0F, 1.0F, 1.0F, 0.98F).endVertex();
        buf.vertex(m, 0.0F, 0.07F,  cross).color(1.0F, 1.0F, 1.0F, 0.98F).endVertex();

        // Золотые стрелки вверх при захвате уступа / полублока
        if (target.isSafe() && target.isLedgeVault()) {
            float bob = 0.16F * Mth.sin(time * 3.0F);
            float aw = 0.26F * distScale;
            for (int k = 0; k < 2; k++) {
                float yBase = 0.42F + k * 0.38F + bob;
                buf.vertex(m, -aw, yBase, 0.0F).color(1.0F, 0.92F, 0.35F, 1.0F).endVertex();
                buf.vertex(m, 0.0F, yBase + aw, 0.0F).color(1.0F, 0.92F, 0.35F, 1.0F).endVertex();
                buf.vertex(m, 0.0F, yBase + aw, 0.0F).color(1.0F, 0.92F, 0.35F, 1.0F).endVertex();
                buf.vertex(m,  aw, yBase, 0.0F).color(1.0F, 0.92F, 0.35F, 1.0F).endVertex();
            }
        }

        tesselator.end();

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }
}
