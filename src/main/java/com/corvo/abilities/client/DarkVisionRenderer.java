package com.corvo.abilities.client;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = CorvoAbilitiesMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class DarkVisionRenderer {
    // Было 48 блоков -> увеличено на 100 блоков (148 блоков)
    private static final double PLAYER_RADIUS_SQ = 148.0 * 148.0;
    private static final double HOSTILE_RADIUS_SQ = 36.0 * 36.0;

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (!ClientAbilityState.hasOutsiderMark || !ClientAbilityState.darkVisionActive) return;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        float pt = event.getPartialTick();

        List<AABB> playerBoxes = new ArrayList<>();
        List<AABB> hostileBoxes = new ArrayList<>();

        // Игроки в радиусе 148 блоков (берём из списка всех игроков уровня)
        for (Player target : mc.level.players()) {
            if (target == mc.player || !target.isAlive() || target.isSpectator()) continue;
            if (target.distanceToSqr(mc.player) <= PLAYER_RADIUS_SQ) {
                playerBoxes.add(getInterpolatedBox(target, pt));
            }
        }

        // Враждебные мобы рядом (до 36 блоков)
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == mc.player || !entity.isAlive()) continue;
            if (entity instanceof LivingEntity living && entity instanceof Enemy) {
                if (living.distanceToSqr(mc.player) <= HOSTILE_RADIUS_SQ) {
                    hostileBoxes.add(getInterpolatedBox(living, pt));
                }
            }
        }

        if (playerBoxes.isEmpty() && hostileBoxes.isEmpty()) return;

        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        Matrix4f matrix = poseStack.last().pose();

        // 1. Полупрозрачная заливка силуэтов
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (AABB box : playerBoxes) {
            drawFilledBox(buffer, matrix, box, 1.0F, 0.80F, 0.16F, 0.30F);
        }
        for (AABB box : hostileBoxes) {
            drawFilledBox(buffer, matrix, box, 1.0F, 0.38F, 0.12F, 0.24F);
        }
        tesselator.end();

        // 2. Яркие контуры поверх силуэтов
        RenderSystem.lineWidth(2.4F);
        buffer.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
        for (AABB box : playerBoxes) {
            drawWireframeBox(buffer, matrix, box, 1.0F, 0.92F, 0.28F, 0.96F);
        }
        for (AABB box : hostileBoxes) {
            drawWireframeBox(buffer, matrix, box, 1.0F, 0.52F, 0.18F, 0.90F);
        }
        tesselator.end();

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static AABB getInterpolatedBox(Entity target, float pt) {
        double x = Mth.lerp(pt, target.xo, target.getX());
        double y = Mth.lerp(pt, target.yo, target.getY());
        double z = Mth.lerp(pt, target.zo, target.getZ());
        return target.getBoundingBox()
                .move(-target.getX(), -target.getY(), -target.getZ())
                .move(x, y, z)
                .inflate(0.05);
    }

    private static void drawFilledBox(BufferBuilder buf, Matrix4f m, AABB b, float r, float g, float bl, float a) {
        float x1 = (float) b.minX, y1 = (float) b.minY, z1 = (float) b.minZ;
        float x2 = (float) b.maxX, y2 = (float) b.maxY, z2 = (float) b.maxZ;

        buf.vertex(m, x1, y1, z1).color(r, g, bl, a).endVertex();
        buf.vertex(m, x2, y1, z1).color(r, g, bl, a).endVertex();
        buf.vertex(m, x2, y1, z2).color(r, g, bl, a).endVertex();
        buf.vertex(m, x1, y1, z2).color(r, g, bl, a).endVertex();

        buf.vertex(m, x1, y2, z1).color(r, g, bl, a).endVertex();
        buf.vertex(m, x1, y2, z2).color(r, g, bl, a).endVertex();
        buf.vertex(m, x2, y2, z2).color(r, g, bl, a).endVertex();
        buf.vertex(m, x2, y2, z1).color(r, g, bl, a).endVertex();

        buf.vertex(m, x1, y1, z1).color(r, g, bl, a).endVertex();
        buf.vertex(m, x1, y2, z1).color(r, g, bl, a).endVertex();
        buf.vertex(m, x2, y2, z1).color(r, g, bl, a).endVertex();
        buf.vertex(m, x2, y1, z1).color(r, g, bl, a).endVertex();

        buf.vertex(m, x1, y1, z2).color(r, g, bl, a).endVertex();
        buf.vertex(m, x2, y1, z2).color(r, g, bl, a).endVertex();
        buf.vertex(m, x2, y2, z2).color(r, g, bl, a).endVertex();
        buf.vertex(m, x1, y2, z2).color(r, g, bl, a).endVertex();

        buf.vertex(m, x1, y1, z1).color(r, g, bl, a).endVertex();
        buf.vertex(m, x1, y1, z2).color(r, g, bl, a).endVertex();
        buf.vertex(m, x1, y2, z2).color(r, g, bl, a).endVertex();
        buf.vertex(m, x1, y2, z1).color(r, g, bl, a).endVertex();

        buf.vertex(m, x2, y1, z1).color(r, g, bl, a).endVertex();
        buf.vertex(m, x2, y2, z1).color(r, g, bl, a).endVertex();
        buf.vertex(m, x2, y2, z2).color(r, g, bl, a).endVertex();
        buf.vertex(m, x2, y1, z2).color(r, g, bl, a).endVertex();
    }

    private static void drawWireframeBox(BufferBuilder buf, Matrix4f m, AABB b, float r, float g, float bl, float a) {
        float x1 = (float) b.minX, y1 = (float) b.minY, z1 = (float) b.minZ;
        float x2 = (float) b.maxX, y2 = (float) b.maxY, z2 = (float) b.maxZ;

        line(buf, m, x1, y1, z1, x2, y1, z1, r, g, bl, a);
        line(buf, m, x2, y1, z1, x2, y1, z2, r, g, bl, a);
        line(buf, m, x2, y1, z2, x1, y1, z2, r, g, bl, a);
        line(buf, m, x1, y1, z2, x1, y1, z1, r, g, bl, a);

        line(buf, m, x1, y2, z1, x2, y2, z1, r, g, bl, a);
        line(buf, m, x2, y2, z1, x2, y2, z2, r, g, bl, a);
        line(buf, m, x2, y2, z2, x1, y2, z2, r, g, bl, a);
        line(buf, m, x1, y2, z2, x1, y2, z1, r, g, bl, a);

        line(buf, m, x1, y1, z1, x1, y2, z1, r, g, bl, a);
        line(buf, m, x2, y1, z1, x2, y2, z1, r, g, bl, a);
        line(buf, m, x2, y1, z2, x2, y2, z2, r, g, bl, a);
        line(buf, m, x1, y1, z2, x1, y2, z2, r, g, bl, a);
    }

    private static void line(BufferBuilder buf, Matrix4f m,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float r, float g, float bl, float a) {
        buf.vertex(m, x1, y1, z1).color(r, g, bl, a).endVertex();
        buf.vertex(m, x2, y2, z2).color(r, g, bl, a).endVertex();
    }
}
