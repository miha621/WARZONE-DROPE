package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.entity.GasMissileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 3D-рендерер баллистической газовой ракеты с субкадровой (60-240 FPS) интерполяцией дуги!
 */
public class GasMissileRenderer extends EntityRenderer<GasMissileEntity> {
    public static final ResourceLocation TEX =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/gas_missile.png");

    private static final float[] UV_BODY = {0.02F, 0.02F, 0.48F, 0.48F};
    private static final float[] UV_WARHEAD = {0.52F, 0.02F, 0.98F, 0.48F};
    private static final float[] UV_FINS = {0.02F, 0.52F, 0.48F, 0.98F};
    private static final float[] UV_FLAME = {0.52F, 0.52F, 0.98F, 0.98F};

    public GasMissileRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
    @Override
    public ResourceLocation getTextureLocation(GasMissileEntity entity) { return TEX; }
    @Override
    public boolean shouldRender(GasMissileEntity entity, Frustum frustum, double x, double y, double z) { return !entity.isExploded(); }

    @Override
    public void render(GasMissileEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.isExploded()) return;

        float smoothT = Mth.clamp((entity.clientAgeSmooth + partialTick) / (float) GasMissileEntity.FLIGHT_TICKS, 0.0F, 1.0F);
        Vec3 exactPos = entity.sampleArc(smoothT);
        Vec3 interpEntPos = new Vec3(
                Mth.lerp(partialTick, entity.xo, entity.getX()),
                Mth.lerp(partialTick, entity.yo, entity.getY()),
                Mth.lerp(partialTick, entity.zo, entity.getZ())
        );
        Vec3 delta = exactPos.subtract(interpEntPos);

        Vec3 vel = entity.sampleVelocity(smoothT);
        float yaw = entity.getYRot();
        float pitch = entity.getXRot();
        if (vel.lengthSqr() > 0.0001) {
            double horiz = Math.hypot(vel.x, vel.z);
            yaw = (float) Math.toDegrees(Math.atan2(-vel.x, vel.z));
            pitch = (float) -Math.toDegrees(Math.atan2(vel.y, Math.max(0.001, horiz)));
        }

        float time = entity.clientAgeSmooth + partialTick;

        poseStack.pushPose();
        poseStack.translate(delta.x, delta.y, delta.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        poseStack.mulPose(Axis.ZP.rotationDegrees(time * 9.0F));

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEX));
        int light = Math.max(packedLight, LightTexture.pack(12, 15));

        box(poseStack, vc, -0.78F, -0.78F, -4.0F, 0.78F, 0.78F, 2.2F, UV_BODY, light);
        box(poseStack, vc, -0.68F, -0.68F, 2.2F, 0.68F, 0.68F, 4.0F, UV_WARHEAD, light);
        box(poseStack, vc, -0.44F, -0.44F, 4.0F, 0.44F, 0.44F, 5.1F, UV_WARHEAD, light);
        box(poseStack, vc, -0.22F, -0.22F, 5.1F, 0.22F, 0.22F, 5.8F, UV_WARHEAD, light);

        box(poseStack, vc, -0.10F, -2.05F, -4.2F, 0.10F, 2.05F, -2.2F, UV_FINS, light);
        box(poseStack, vc, -2.05F, -0.10F, -4.2F, 2.05F, 0.10F, -2.2F, UV_FINS, light);
        box(poseStack, vc, -0.58F, -0.58F, -4.65F, 0.58F, 0.58F, -4.0F, UV_FINS, light);

        float flameLen = 2.8F + Mth.sin(time * 2.1F) * 0.55F;
        box(poseStack, vc, -0.48F, -0.48F, -4.65F - flameLen, 0.48F, 0.48F, -4.65F, UV_FLAME, LightTexture.FULL_BRIGHT);
        box(poseStack, vc, -0.26F, -0.26F, -4.65F - flameLen * 1.5F, 0.26F, 0.26F, -4.65F - flameLen, UV_FLAME, LightTexture.FULL_BRIGHT);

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
