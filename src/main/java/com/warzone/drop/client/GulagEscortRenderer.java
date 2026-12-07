package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.data.GulagManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Оптимизированный и высокодетализированный 3D-рендерер охраны ГУЛАГа в кат-сцене конвоя (v3.3.0):
 * - Без принудительного сброса буфера endBatch() и без запросов освещения чанков каждый кадр ->
 *   идеально плавный и стабильный FPS!
 * - Детализированная экипировка охраны: баллистический шлем Ops-Core, двойной 3D ПНВ со светящимися
 *   зелёными линзами, тактические наушники с микрофоном, баллистические очки, объёмный бронежилет
 *   с 3 подсумками, плечевая защита, кобуры, 3D наколенники, рюкзак с рацией и штурмовая винтовка
 *   с глушителем, прицелом и магазином!
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class GulagEscortRenderer {
    public static final ResourceLocation GUARD_TEX =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/gulag_guard.png");

    private static final float[] UV_UNIFORM = {0.01F, 0.01F, 0.24F, 0.24F};
    private static final float[] UV_VEST    = {0.26F, 0.01F, 0.49F, 0.24F};
    private static final float[] UV_HELMET  = {0.51F, 0.01F, 0.74F, 0.24F};
    private static final float[] UV_FACE    = {0.76F, 0.01F, 0.99F, 0.24F};
    private static final float[] UV_SLEEVE  = {0.01F, 0.26F, 0.24F, 0.49F};
    private static final float[] UV_BOOTS   = {0.26F, 0.26F, 0.49F, 0.49F};
    private static final float[] UV_RIFLE   = {0.51F, 0.26F, 0.74F, 0.49F};
    private static final float[] UV_NVG     = {0.76F, 0.26F, 0.99F, 0.49F};

    private static final int CORRIDOR_LIGHT = LightTexture.pack(12, 10);

    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        if (ClientDropState.gulagState != GulagManager.GSTATE_INTRO) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        float pt = event.getPartialTick();
        float elapsed = ClientDropState.gulagIntroElapsed + pt;
        float prog = Mth.clamp(elapsed / (float) GulagManager.INTRO_TICKS, 0.0F, 1.0F);

        double ax = ClientDropState.gulagArenaX;
        double ay = ClientDropState.gulagArenaY;
        double az = ClientDropState.gulagArenaZ;
        double fwdZ = ClientDropState.gulagSideA ? 1.0 : -1.0;
        double leftSignX = fwdZ;
        float baseYaw = ClientDropState.gulagSideA ? 0.0F : 180.0F;

        float walkFrac = Mth.clamp(prog / 0.76F, 0.0F, 1.0F);
        float smoothWalk = walkFrac * walkFrac * (3.0F - 2.0F * walkFrac);
        double prisonerZ = az - fwdZ * Mth.lerp(smoothWalk, 24.8, 14.5);

        float stepAside = Mth.clamp((prog - 0.70F) / 0.18F, 0.0F, 1.0F);
        float shovePush = (prog >= 0.74F && prog <= 0.88F)
                ? Mth.sin(((prog - 0.74F) / 0.14F) * (float) Math.PI) : 0.0F;

        double leftGuardX  = ax + leftSignX * (0.78 + stepAside * 0.36);
        double leftGuardZ  = prisonerZ + fwdZ * (1.28 - stepAside * 0.45);
        double rightGuardX = ax - leftSignX * (0.76 + stepAside * 0.36);
        double rightGuardZ = prisonerZ + fwdZ * (1.02 - stepAside * 0.35);

        float strideAmp = 1.0F - stepAside;
        float walkCycle = elapsed * 0.24F;

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();
        MultiBufferSource.BufferSource bufSrc = mc.renderBuffers().bufferSource();
        VertexConsumer vc = bufSrc.getBuffer(RenderType.entityCutoutNoCull(GUARD_TEX));

        // 1. Левый боец-конвоир
        ps.pushPose();
        ps.translate(leftGuardX - camPos.x, ay - camPos.y, leftGuardZ - camPos.z);
        renderDetailedGuard(ps, vc, CORRIDOR_LIGHT, baseYaw - 18.0F - stepAside * 42.0F, walkCycle, strideAmp, true, shovePush, -32.0F);
        ps.popPose();

        // 2. Правый боец-конвоир
        ps.pushPose();
        ps.translate(rightGuardX - camPos.x, ay - camPos.y, rightGuardZ - camPos.z);
        renderDetailedGuard(ps, vc, CORRIDOR_LIGHT, baseYaw + 20.0F + stepAside * 44.0F, walkCycle + (float) Math.PI, strideAmp, false, shovePush, 36.0F);
        ps.popPose();
    }

    private static void renderDetailedGuard(PoseStack ps, VertexConsumer vc, int light,
                                            float yawDeg, float walkCycle, float strideAmp,
                                            boolean isLeftGuard, float shovePush, float headTurnTowardPlayer) {
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));

        float legSwing = Mth.sin(walkCycle) * 30.0F * strideAmp;
        float bodyBob = Math.abs(Mth.cos(walkCycle)) * 0.042F * strideAmp;
        ps.translate(0.0F, bodyBob, 0.0F);

        // --- НОГИ + НАБЕДРЕННАЯ КОБУРА + 3D НАКОЛЕННИКИ + БЕРЦЫ ---
        ps.pushPose();
        ps.translate(0.125F, 0.75F, 0.0F);
        ps.mulPose(Axis.XP.rotationDegrees(legSwing));
        box(ps, vc, -0.115F, -0.52F, -0.115F, 0.115F, 0.0F, 0.115F, UV_UNIFORM, light);
        box(ps, vc, -0.125F, -0.75F, -0.135F, 0.125F, -0.50F, 0.130F, UV_BOOTS, light);
        box(ps, vc, -0.095F, -0.44F,  0.105F, 0.095F, -0.28F, 0.155F, UV_BOOTS, light); // 3D наколенник
        box(ps, vc,  0.105F, -0.28F, -0.085F, 0.165F, -0.06F, 0.085F, UV_BOOTS, light); // боковой подсумок
        ps.popPose();

        ps.pushPose();
        ps.translate(-0.125F, 0.75F, 0.0F);
        ps.mulPose(Axis.XP.rotationDegrees(-legSwing));
        box(ps, vc, -0.115F, -0.52F, -0.115F, 0.115F, 0.0F, 0.115F, UV_UNIFORM, light);
        box(ps, vc, -0.125F, -0.75F, -0.135F, 0.125F, -0.50F, 0.130F, UV_BOOTS, light);
        box(ps, vc, -0.095F, -0.44F,  0.105F, 0.095F, -0.28F, 0.155F, UV_BOOTS, light); // 3D наколенник
        box(ps, vc, -0.165F, -0.28F, -0.085F, -0.105F, -0.06F, 0.085F, UV_RIFLE, light); // кобура с пистолетом
        ps.popPose();

        // --- ТОРС + ТЯЖЁЛЫЙ БРОНЕЖИЛЕТ MOLLE + 3 ПОДСУМКА + ВОРОТНИК + НАПЛЕЧНИКИ + РЮКЗАК ---
        box(ps, vc, -0.25F, 0.74F, -0.13F, 0.25F, 1.46F, 0.13F, UV_UNIFORM, light);
        box(ps, vc, -0.28F, 0.80F, -0.17F, 0.28F, 1.43F, 0.17F, UV_VEST, light);
        box(ps, vc, -0.22F, 1.41F, -0.19F, 0.22F, 1.50F, 0.19F, UV_BOOTS, light); // баллистический воротник
        // 3 объёмных подсумка на груди
        for (float px = -0.21F; px <= 0.11F; px += 0.155F) {
            box(ps, vc, px, 0.84F, 0.16F, px + 0.11F, 1.07F, 0.23F, UV_BOOTS, light);
        }
        // Поясной тактический ремень + рация сзади + антенна
        box(ps, vc, -0.29F, 0.73F, -0.18F, 0.29F, 0.82F, 0.18F, UV_BOOTS, light);
        box(ps, vc, -0.21F, 0.90F, -0.29F, 0.21F, 1.38F, -0.16F, UV_BOOTS, light);
        box(ps, vc,  0.15F, 1.38F, -0.25F, 0.175F, 1.86F, -0.225F, UV_RIFLE, light);

        // --- ГОЛОВА: ШЛЕМ OPS-CORE + 3D НАУШНИКИ + ДВОЙНОЙ ПНВ С ЯРКИМИ ЗЕЛЁНЫМИ ЛИНЗАМИ! ---
        ps.pushPose();
        ps.translate(0.0F, 1.46F, 0.0F);
        float lookTurn = headTurnTowardPlayer * (0.65F + 0.35F * Mth.sin(walkCycle * 0.45F));
        ps.mulPose(Axis.YP.rotationDegrees(lookTurn));
        boxFaceFront(ps, vc, -0.23F, 0.0F, -0.23F, 0.23F, 0.44F, 0.23F, UV_HELMET, UV_FACE, light);
        // Баллистический шлем + боковые рельсы
        box(ps, vc, -0.265F, 0.21F, -0.265F, 0.265F, 0.49F, 0.265F, UV_HELMET, light);
        // Тактические наушники по бокам
        box(ps, vc,  0.235F, 0.08F, -0.09F, 0.305F, 0.27F, 0.09F, UV_BOOTS, light);
        box(ps, vc, -0.305F, 0.08F, -0.09F, -0.235F, 0.27F, 0.09F, UV_BOOTS, light);
        // Кронштейн и две объёмные трубки ПНВ со светящимися зелёными линзами!
        box(ps, vc, -0.09F, 0.34F, 0.24F, 0.09F, 0.45F, 0.33F, UV_RIFLE, light);
        boxFaceFront(ps, vc, -0.15F, 0.28F, 0.29F, -0.04F, 0.39F, 0.41F, UV_RIFLE, UV_NVG, LightTexture.FULL_BRIGHT);
        boxFaceFront(ps, vc,  0.04F, 0.28F, 0.29F,  0.15F, 0.39F, 0.41F, UV_RIFLE, UV_NVG, LightTexture.FULL_BRIGHT);
        ps.popPose();

        // --- РУКИ + ПЛЕЧЕВЫЕ ЩИТКИ + ДЕТАЛИЗИРОВАННАЯ ШТУРМОВАЯ ВИНТОВКА С ГЛУШИТЕЛЕМ И ПРИЦЕЛОМ ---
        float leftArmPitch  = -38.0F - legSwing * 0.18F + (isLeftGuard ? 0.0F : -shovePush * 42.0F);
        float rightArmPitch = -42.0F + legSwing * 0.18F + (isLeftGuard ? -shovePush * 42.0F : 0.0F);

        ps.pushPose();
        ps.translate(0.36F, 1.36F, 0.0F);
        ps.mulPose(Axis.XP.rotationDegrees(leftArmPitch));
        ps.mulPose(Axis.ZP.rotationDegrees(-8.0F));
        box(ps, vc, -0.115F, -0.52F, -0.115F, 0.115F, 0.09F, 0.115F, UV_SLEEVE, light);
        box(ps, vc, -0.13F, -0.10F, -0.13F, 0.13F, 0.10F, 0.13F, UV_BOOTS, light); // наплечник
        box(ps, vc, -0.11F, -0.68F, -0.11F, 0.11F, -0.52F, 0.11F, UV_BOOTS, light);
        ps.popPose();

        ps.pushPose();
        ps.translate(-0.36F, 1.36F, 0.0F);
        ps.mulPose(Axis.XP.rotationDegrees(rightArmPitch));
        ps.mulPose(Axis.ZP.rotationDegrees(10.0F));
        box(ps, vc, -0.115F, -0.52F, -0.115F, 0.115F, 0.09F, 0.115F, UV_SLEEVE, light);
        box(ps, vc, -0.13F, -0.10F, -0.13F, 0.13F, 0.10F, 0.13F, UV_BOOTS, light); // наплечник
        box(ps, vc, -0.11F, -0.68F, -0.11F, 0.11F, -0.52F, 0.11F, UV_BOOTS, light);
        // Детализированная 3D штурмовая винтовка (приклад, корпус, коллиматорный прицел, магазин, цевьё, глушитель!)
        box(ps, vc, -0.055F, -0.65F, -0.26F, 0.055F, -0.49F, 0.44F, UV_RIFLE, light);  // ресивер и цевьё
        box(ps, vc, -0.045F, -0.64F, -0.46F, 0.045F, -0.51F, -0.26F, UV_BOOTS, light); // тактический приклад
        box(ps, vc, -0.040F, -0.49F,  0.02F, 0.040F, -0.41F,  0.18F, UV_BOOTS, light); // коллиматорный прицел
        box(ps, vc, -0.036F, -0.84F,  0.06F, 0.036F, -0.64F,  0.17F, UV_BOOTS, light); // магазин
        box(ps, vc, -0.032F, -0.61F,  0.44F, 0.032F, -0.53F,  0.80F, UV_BOOTS, light); // ствол + глушитель
        ps.popPose();
    }

    private static void box(PoseStack ps, VertexConsumer vc,
                            float x1, float y1, float z1, float x2, float y2, float z2,
                            float[] uv, int light) {
        boxFaceFront(ps, vc, x1, y1, z1, x2, y2, z2, uv, uv, light);
    }

    private static void boxFaceFront(PoseStack ps, VertexConsumer vc,
                                     float x1, float y1, float z1, float x2, float y2, float z2,
                                     float[] uv, float[] frontUv, int light) {
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
        float fu0 = frontUv[0], fv0 = frontUv[1], fu1 = frontUv[2], fv1 = frontUv[3];

        quad(vc, m, n, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, u0, v0, u1, v1, light, 0, -1, 0);
        quad(vc, m, n, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, u0, v0, u1, v1, light, 0, 1, 0);
        quad(vc, m, n, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, u0, v0, u1, v1, light, 0, 0, -1);
        quad(vc, m, n, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, fu0, fv0, fu1, fv1, light, 0, 0, 1);
        quad(vc, m, n, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, u0, v0, u1, v1, light, -1, 0, 0);
        quad(vc, m, n, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, u0, v0, u1, v1, light, 1, 0, 0);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             float u0, float v0, float u1, float v1, int light, float nx, float ny, float nz) {
        vc.vertex(m, x1, y1, z1).color(255, 255, 255, 255).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(255, 255, 255, 255).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(255, 255, 255, 255).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x4, y4, z4).color(255, 255, 255, 255).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
