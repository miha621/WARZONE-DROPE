package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.data.GulagManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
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
 * 3D-рендерер двух вооружённых бойцов-конвоиров ГУЛАГа во время кат-сцены от 1-го лица (v3.1.0):
 * - Бойцы в полной тактической экипировке (шлем, баллистические очки, балаклава, бронежилет MOLLE,
 *   берцы, штурмовая винтовка) ведут игрока по тёмному тюремному коридору прямо в камеру ГУЛАГа!
 * - Анимация шага, движения рук и поворота головы в сторону пленника работает плавно на 60–240 FPS!
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class GulagEscortRenderer {
    public static final ResourceLocation GUARD_TEX =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/gulag_guard.png");

    // 4x4 UV-зоны 128x128 текстуры gulag_guard.png
    private static final float[] UV_UNIFORM = {0.01F, 0.01F, 0.24F, 0.24F};
    private static final float[] UV_VEST    = {0.26F, 0.01F, 0.49F, 0.24F};
    private static final float[] UV_HELMET  = {0.51F, 0.01F, 0.74F, 0.24F};
    private static final float[] UV_FACE    = {0.76F, 0.01F, 0.99F, 0.24F};
    private static final float[] UV_SLEEVE  = {0.01F, 0.26F, 0.24F, 0.49F};
    private static final float[] UV_BOOTS   = {0.26F, 0.26F, 0.49F, 0.49F};
    private static final float[] UV_RIFLE   = {0.51F, 0.26F, 0.74F, 0.49F};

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
        // Side A идёт с севера (-25.0) на юг (-11.0, yaw=0, fwdZ=+1, left=+X, right=-X)
        // Side B идёт с юга (+25.0) на север (+11.0, yaw=180, fwdZ=-1, left=-X, right=+X)
        double fwdZ = ClientDropState.gulagSideA ? 1.0 : -1.0;
        double leftSignX = fwdZ; // При взгляде вдоль +Z лево=+X; при взгляде вдоль -Z лево=-X!
        float baseYaw = ClientDropState.gulagSideA ? 0.0F : 180.0F;

        // Позиция бойцов-конвоиров: идут чуть впереди слева и справа от игрока,
        // останавливаются у порога тюремной двери (z = ±14.8), пропуская/заталкивая вас внутрь камеры!
        float walkFrac = Mth.clamp(prog / 0.76F, 0.0F, 1.0F);
        float smoothWalk = walkFrac * walkFrac * (3.0F - 2.0F * walkFrac);
        double prisonerZ = az - fwdZ * Mth.lerp(smoothWalk, 24.8, 14.5);

        // Перед дверью камеры конвоиры чуть притормаживают и расступаются у входа (prog 0.72..1.0)
        float stepAside = Mth.clamp((prog - 0.70F) / 0.18F, 0.0F, 1.0F);
        float shovePush = (prog >= 0.74F && prog <= 0.88F)
                ? Mth.sin(((prog - 0.74F) / 0.14F) * (float) Math.PI) : 0.0F;

        double leftGuardX  = ax + leftSignX * (0.78 + stepAside * 0.36);
        double leftGuardZ  = prisonerZ + fwdZ * (1.28 - stepAside * 0.45);
        double rightGuardX = ax - leftSignX * (0.76 + stepAside * 0.36);
        double rightGuardZ = prisonerZ + fwdZ * (1.02 - stepAside * 0.35);

        // Замедляем шаг, когда бойцы остановились у железных ворот
        float strideAmp = 1.0F - stepAside;
        float walkCycle = elapsed * 0.24F;

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();
        MultiBufferSource.BufferSource bufSrc = mc.renderBuffers().bufferSource();
        VertexConsumer vc = bufSrc.getBuffer(RenderType.entityCutoutNoCull(GUARD_TEX));

        BlockPos lightPos = BlockPos.containing(ax, ay + 1.5, prisonerZ + fwdZ);
        int worldLight = LevelRenderer.getLightColor(mc.level, lightPos);
        int light = Math.max(worldLight, LightTexture.pack(10, 8));

        // 1. Левый боец-конвоир (идёт чуть впереди слева, оглядывается вправо на вас!)
        ps.pushPose();
        ps.translate(leftGuardX - camPos.x, ay - camPos.y, leftGuardZ - camPos.z);
        float leftYaw = baseYaw - 18.0F - stepAside * 42.0F;
        renderTacticalSoldier(ps, vc, light, leftYaw, walkCycle, strideAmp, true, shovePush, -32.0F);
        ps.popPose();

        // 2. Правый боец-конвоир (идёт справа, контролирует винтовкой и толкает в камеру!)
        ps.pushPose();
        ps.translate(rightGuardX - camPos.x, ay - camPos.y, rightGuardZ - camPos.z);
        float rightYaw = baseYaw + 20.0F + stepAside * 44.0F;
        renderTacticalSoldier(ps, vc, light, rightYaw, walkCycle + (float) Math.PI, strideAmp, false, shovePush, 36.0F);
        ps.popPose();

        bufSrc.endBatch(RenderType.entityCutoutNoCull(GUARD_TEX));
    }

    private static void renderTacticalSoldier(PoseStack ps, VertexConsumer vc, int light,
                                              float yawDeg, float walkCycle, float strideAmp,
                                              boolean isLeftGuard, float shovePush, float headTurnTowardPlayer) {
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));

        float legSwing = Mth.sin(walkCycle) * 32.0F * strideAmp;
        float bodyBob = Math.abs(Mth.cos(walkCycle)) * 0.045F * strideAmp;
        ps.translate(0.0F, bodyBob, 0.0F);

        // --- НОГИ (бёдра + чёрные тактические берцы) ---
        ps.pushPose();
        ps.translate(0.125F, 0.75F, 0.0F);
        ps.mulPose(Axis.XP.rotationDegrees(legSwing));
        box(ps, vc, -0.115F, -0.52F, -0.115F, 0.115F, 0.0F, 0.115F, UV_UNIFORM, light);
        box(ps, vc, -0.122F, -0.75F, -0.130F, 0.122F, -0.50F, 0.125F, UV_BOOTS, light);
        ps.popPose();

        ps.pushPose();
        ps.translate(-0.125F, 0.75F, 0.0F);
        ps.mulPose(Axis.XP.rotationDegrees(-legSwing));
        box(ps, vc, -0.115F, -0.52F, -0.115F, 0.115F, 0.0F, 0.115F, UV_UNIFORM, light);
        box(ps, vc, -0.122F, -0.75F, -0.130F, 0.122F, -0.50F, 0.125F, UV_BOOTS, light);
        ps.popPose();

        // --- ТОРС + ТЯЖЁЛЫЙ БРОНЕЖИЛЕТ MOLLE + ПЛЕЧЕВЫЕ НАКЛАДКИ ---
        box(ps, vc, -0.25F, 0.74F, -0.13F, 0.25F, 1.46F, 0.13F, UV_UNIFORM, light);
        box(ps, vc, -0.28F, 0.80F, -0.165F, 0.28F, 1.43F, 0.165F, UV_VEST, light);
        // Тактический рюкзак / радиостанция на спине бойца (хорошо виден спереди/сбоку!)
        box(ps, vc, -0.20F, 0.90F, -0.26F, 0.20F, 1.38F, -0.16F, UV_BOOTS, light);
        box(ps, vc,  0.14F, 1.38F, -0.24F, 0.16F, 1.82F, -0.21F, UV_RIFLE, light); // Антенна рации на спине

        // --- ГОЛОВА В ШЛЕМЕ, БАЛАКЛАВЕ И ТАКТИЧЕСКИХ ОЧКАХ (поглядывает на пленника!) ---
        ps.pushPose();
        ps.translate(0.0F, 1.46F, 0.0F);
        float lookTurn = headTurnTowardPlayer * (0.65F + 0.35F * Mth.sin(walkCycle * 0.45F));
        ps.mulPose(Axis.YP.rotationDegrees(lookTurn));
        // Лицо в балаклаве + очки спереди (+Z)
        boxFaceFront(ps, vc, -0.23F, 0.0F, -0.23F, 0.23F, 0.44F, 0.23F, UV_HELMET, UV_FACE, light);
        // Утолщённый тактический баллистический шлем + крепление ПНВ сверху
        box(ps, vc, -0.26F, 0.22F, -0.26F, 0.26F, 0.48F, 0.26F, UV_HELMET, light);
        box(ps, vc, -0.07F, 0.36F,  0.24F, 0.07F, 0.46F, 0.32F, UV_RIFLE, light);
        ps.popPose();

        // --- ЛЕВАЯ РУКА (+X) И ПРАВАЯ РУКА (-X) + ТАКТИЧЕСКАЯ ВИНТОВКА ---
        // Бойцы держат оружие наготове на груди; ближняя к игроку рука делает толчок при заходе в камеру!
        float leftArmPitch  = -38.0F - legSwing * 0.20F + (isLeftGuard ? 0.0F : -shovePush * 42.0F);
        float rightArmPitch = -42.0F + legSwing * 0.20F + (isLeftGuard ? -shovePush * 42.0F : 0.0F);

        // Левая рука (+X)
        ps.pushPose();
        ps.translate(0.35F, 1.36F, 0.0F);
        ps.mulPose(Axis.XP.rotationDegrees(leftArmPitch));
        ps.mulPose(Axis.ZP.rotationDegrees(-8.0F));
        box(ps, vc, -0.105F, -0.52F, -0.105F, 0.105F, 0.08F, 0.105F, UV_SLEEVE, light);
        box(ps, vc, -0.105F, -0.68F, -0.105F, 0.105F, -0.52F, 0.105F, UV_BOOTS, light);
        ps.popPose();

        // Правая рука (-X) + Штурмовая винтовка в руках!
        ps.pushPose();
        ps.translate(-0.35F, 1.36F, 0.0F);
        ps.mulPose(Axis.XP.rotationDegrees(rightArmPitch));
        ps.mulPose(Axis.ZP.rotationDegrees(10.0F));
        box(ps, vc, -0.105F, -0.52F, -0.105F, 0.105F, 0.08F, 0.105F, UV_SLEEVE, light);
        box(ps, vc, -0.105F, -0.68F, -0.105F, 0.105F, -0.52F, 0.105F, UV_BOOTS, light);
        // 3D Штурмовая винтовка конвоира (ствольная коробка, ствол, магазин, приклад)
        box(ps, vc, -0.05F, -0.64F, -0.22F, 0.05F, -0.50F, 0.42F, UV_RIFLE, light);
        box(ps, vc, -0.03F, -0.60F,  0.42F, 0.03F, -0.54F, 0.72F, UV_BOOTS, light);
        box(ps, vc, -0.035F, -0.82F, 0.06F, 0.035F, -0.64F, 0.16F, UV_BOOTS, light);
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
