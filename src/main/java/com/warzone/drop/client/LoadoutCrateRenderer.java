package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.entity.LoadoutCrateEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class LoadoutCrateRenderer extends EntityRenderer<LoadoutCrateEntity> {
    public static final ResourceLocation TEX =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/loadout_crate.png");

    private static final float[] FULL_UV = {0.01F, 0.01F, 0.99F, 0.99F};
    private static final float[] CHUTE_UV = {0.02F, 0.52F, 0.48F, 0.98F};

    public LoadoutCrateRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(LoadoutCrateEntity entity) {
        return TEX;
    }

    @Override
    public void render(LoadoutCrateEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEX));
        box(poseStack, vc, -0.72F, 0.0F, -0.72F, 0.72F, 1.32F, 0.72F, FULL_UV, packedLight);

        // Пока ящик спускается с неба — рисуем над ним большой военный парашют!
        if (!entity.isLanded()) {
            VertexConsumer chuteVc = buffer.getBuffer(RenderType.entityCutoutNoCull(DropPlaneRenderer.PLANE_TEXTURE));
            float[][] panels = {{-1.7F, -0.35F, -22.0F}, {0.0F, 0.0F, 0.0F}, {1.7F, -0.35F, 22.0F}};
            for (float[] p : panels) {
                poseStack.pushPose();
                poseStack.translate(p[0], 3.8F + p[1], 0.0F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(p[2]));
                box(poseStack, chuteVc, -0.92F, -0.10F, -1.1F, 0.92F, 0.10F, 1.1F, CHUTE_UV, packedLight);
                poseStack.popPose();
            }
        }
        poseStack.popPose();
    }

    private static void box(PoseStack poseStack, VertexConsumer vc,
                            float x1, float y1, float z1, float x2, float y2, float z2,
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
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             float u0, float v0, float u1, float v1, int light, float nx, float ny, float nz) {
        vc.vertex(m, x1, y1, z1).color(255, 255, 255, 255).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(255, 255, 255, 255).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(255, 255, 255, 255).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x4, y4, z4).color(255, 255, 255, 255).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
