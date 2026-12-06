package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.data.DropManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Рендерит объёмный 3D военный парашют-крыло (как в Warzone) над игроком,
 * когда он раскрыл купол после прыжка из самолёта.
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ParachuteRenderer {
    private static final float[] UV_CANOPY = {0.02F, 0.52F, 0.48F, 0.98F};
    private static final float[] UV_CORDS = {0.55F, 0.55F, 0.95F, 0.95F};

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        if (ClientDropState.getPlayerState(player.getId()) != DropManager.STATE_PARACHUTE) return;

        PoseStack poseStack = event.getPoseStack();
        float pt = event.getPartialTick();
        float bodyRot = Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot);
        int light = event.getPackedLight();

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyRot));

        VertexConsumer vc = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(DropPlaneRenderer.PLANE_TEXTURE));

        // 5 изогнутых секций тактического парашюта-крыла над головой игрока
        float canopyY = 3.55F;
        float[][] panels = {
                {-2.05F, -0.45F, -24.0F},
                {-1.10F, -0.12F, -11.0F},
                { 0.00F,  0.00F,   0.0F},
                { 1.10F, -0.12F,  11.0F},
                { 2.05F, -0.45F,  24.0F}
        };

        for (float[] pan : panels) {
            poseStack.pushPose();
            poseStack.translate(pan[0], canopyY + pan[1], 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(pan[2]));
            drawBox(poseStack, vc, -0.58F, -0.10F, -0.82F, 0.58F, 0.10F, 0.82F, UV_CANOPY, light);
            poseStack.popPose();
        }

        // 4 тонкие стропы, соединяющие купол с плечами игрока
        drawCord(poseStack, vc, -0.32F, 1.38F, -0.15F, -1.75F, canopyY - 0.35F, -0.45F, light);
        drawCord(poseStack, vc, -0.32F, 1.38F,  0.15F, -1.75F, canopyY - 0.35F,  0.45F, light);
        drawCord(poseStack, vc,  0.32F, 1.38F, -0.15F,  1.75F, canopyY - 0.35F, -0.45F, light);
        drawCord(poseStack, vc,  0.32F, 1.38F,  0.15F,  1.75F, canopyY - 0.35F,  0.45F, light);

        poseStack.popPose();
    }

    private static void drawCord(PoseStack poseStack, VertexConsumer vc,
                                 float x1, float y1, float z1,
                                 float x2, float y2, float z2, int light) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        float t = 0.025F;
        float u0 = UV_CORDS[0], v0 = UV_CORDS[1], u1 = UV_CORDS[2], v1 = UV_CORDS[3];

        vc.vertex(m, x1 - t, y1, z1).color(255, 255, 255, 255).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x1 + t, y1, z1).color(255, 255, 255, 255).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x2 + t, y2, z2).color(255, 255, 255, 255).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x2 - t, y2, z2).color(255, 255, 255, 255).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
    }

    private static void drawBox(PoseStack poseStack, VertexConsumer vc,
                                float x1, float y1, float z1,
                                float x2, float y2, float z2,
                                float[] uv, int light) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];

        quad(vc, m, n, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, u0, v0, u1, v1, light, 0, -1, 0);
        quad(vc, m, n, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, u0, v0, u1, v1, light, 0, 1, 0);
        quad(vc, m, n, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, u0, v0, u1, v1, light, 0, 0, -1);
        quad(vc, m, n, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, u0, v0, u1, v1, light, 0, 0, 1);
        quad(vc, m, n, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, u0, v0, u1, v1, light, -1, 0, 0);
        quad(vc, m, n, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, u0, v0, u1, v1, light, 1, 0, 0);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float x4, float y4, float z4,
                             float u0, float v0, float u1, float v1,
                             int light, float nx, float ny, float nz) {
        vc.vertex(m, x1, y1, z1).color(255, 255, 255, 255).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(255, 255, 255, 255).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(255, 255, 255, 255).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x4, y4, z4).color(255, 255, 255, 255).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
