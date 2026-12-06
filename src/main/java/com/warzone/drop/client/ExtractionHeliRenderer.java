package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.entity.ExtractionHeliEntity;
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
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 3D-рендерер военного вертолёта эвакуации (Black Hawk — Warzone Victory):
 * - Открытая десантная кабина, тонированный нос, хвостовая балка, полозья/шасси.
 * - Быстро вращающийся 4-лопастный главный несущий винт и хвостовой винт.
 * - Опускающийся тактический трос эвакуации и светящиеся огни (FULL_BRIGHT).
 */
public class ExtractionHeliRenderer extends EntityRenderer<ExtractionHeliEntity> {
    public static final ResourceLocation TEX =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/extraction_heli.png");

    private static final float[] UV_HULL = {0.02F, 0.02F, 0.48F, 0.48F};
    private static final float[] UV_GLASS = {0.52F, 0.02F, 0.98F, 0.48F};
    private static final float[] UV_ROTOR = {0.02F, 0.58F, 0.48F, 0.98F};
    private static final float[] UV_ROTOR_TIP = {0.02F, 0.505F, 0.48F, 0.55F};
    private static final float[] UV_RED = {0.52F, 0.52F, 0.73F, 0.73F};
    private static final float[] UV_GREEN = {0.77F, 0.52F, 0.98F, 0.73F};
    private static final float[] UV_LIGHT = {0.52F, 0.77F, 0.73F, 0.98F};
    private static final float[] UV_ROPE = {0.77F, 0.77F, 0.98F, 0.98F};

    public ExtractionHeliRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
    @Override
    public ResourceLocation getTextureLocation(ExtractionHeliEntity entity) { return TEX; }
    @Override
    public boolean shouldRender(ExtractionHeliEntity entity, Frustum frustum, double x, double y, double z) { return true; }

    @Override
    public void render(ExtractionHeliEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.prevPitchDeg, entity.smoothPitchDeg);
        float rope = Mth.lerp(partialTick, entity.prevRopeExtend, entity.smoothRopeExtend);
        float time = entity.tickCount + partialTick;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.09F) * 1.4F));

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEX));
        int light = Math.max(packedLight, LightTexture.pack(11, 15));
        int bright = LightTexture.FULL_BRIGHT;

        // 1. ОТКРЫТАЯ ДЕСАНТНАЯ КАБИНА (пол, крыша, задняя переборка, стойки — бока открыты!)
        box(poseStack, vc, -1.75F, -0.25F, -2.5F, 1.75F, 0.08F, 2.2F, UV_HULL, light);
        box(poseStack, vc, -1.75F, 2.35F, -2.6F, 1.75F, 2.95F, 2.3F, UV_HULL, light);
        box(poseStack, vc, -1.70F, 0.08F, -2.6F, 1.70F, 2.40F, -2.2F, UV_HULL, light);
        // Потолочные двигатели / редуктор сверху кабины
        box(poseStack, vc, -1.15F, 2.95F, -2.1F, 1.15F, 3.65F, 1.7F, UV_ROTOR, light);
        // Передние и задние стойки дверных проёмов
        box(poseStack, vc, -1.72F, 0.08F,  1.85F, -1.45F, 2.38F,  2.20F, UV_HULL, light);
        box(poseStack, vc,  1.45F, 0.08F,  1.85F,  1.72F, 2.38F,  2.20F, UV_HULL, light);

        // 2. НОС И КАБИНА ПИЛОТОВ
        box(poseStack, vc, -1.65F, -0.15F, 2.2F, 1.65F, 1.15F, 4.7F, UV_HULL, light);
        box(poseStack, vc, -1.52F,  1.05F, 2.2F, 1.52F, 2.35F, 3.9F, UV_GLASS, light);
        box(poseStack, vc, -1.25F,  0.05F, 4.7F, 1.25F, 0.95F, 5.5F, UV_ROTOR, light);

        // 3. ХВОСТОВАЯ БАЛКА, КИЛЬ И СТАБИЛИЗАТОР
        box(poseStack, vc, -0.68F, 1.25F, -8.8F, 0.68F, 2.35F, -2.5F, UV_HULL, light);
        box(poseStack, vc, -0.28F, 1.65F, -10.2F, 0.28F, 4.35F, -8.2F, UV_HULL, light);
        box(poseStack, vc, -2.65F, 1.85F, -9.6F, 2.65F, 2.12F, -8.4F, UV_HULL, light);

        // 4. ПОСАДОЧНЫЕ ПОЛОЗЬЯ / ШАССИ
        box(poseStack, vc, -1.85F, -1.05F, -2.2F, -1.55F, -0.82F, 3.1F, UV_ROTOR, light);
        box(poseStack, vc,  1.55F, -1.05F, -2.2F,  1.85F, -0.82F, 3.1F, UV_ROTOR, light);
        box(poseStack, vc, -1.75F, -0.82F, -1.2F, -1.58F, -0.18F, -0.95F, UV_ROTOR, light);
        box(poseStack, vc,  1.58F, -0.82F, -1.2F,  1.75F, -0.18F, -0.95F, UV_ROTOR, light);
        box(poseStack, vc, -1.75F, -0.82F,  1.3F, -1.58F, -0.18F,  1.55F, UV_ROTOR, light);
        box(poseStack, vc,  1.58F, -0.82F,  1.3F,  1.75F, -0.18F,  1.55F, UV_ROTOR, light);

        // 5. ГЛАВНЫЙ НЕСУЩИЙ ВИНТ (4 длинных лопасти, размах 14.4 блока!)
        box(poseStack, vc, -0.28F, 3.65F, -0.28F, 0.28F, 4.35F, 0.28F, UV_ROTOR, light);
        poseStack.pushPose();
        poseStack.translate(0.0F, 4.25F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 46.0F));
        for (int i = 0; i < 4; i++) {
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            box(poseStack, vc, -0.22F, -0.05F, 0.35F, 0.22F, 0.05F, 6.45F, UV_ROTOR, light);
            box(poseStack, vc, -0.23F, -0.05F, 6.45F, 0.23F, 0.05F, 7.20F, UV_ROTOR_TIP, light);
        }
        poseStack.popPose();

        // 6. ХВОСТОВОЙ РУЛЕВОЙ ВИНТ
        poseStack.pushPose();
        poseStack.translate(0.45F, 3.35F, -9.3F);
        poseStack.mulPose(Axis.XP.rotationDegrees(time * 58.0F));
        for (int i = 0; i < 4; i++) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            box(poseStack, vc, -0.06F, 0.15F, -0.12F, 0.06F, 1.35F, 0.12F, UV_ROTOR, light);
            box(poseStack, vc, -0.06F, 1.35F, -0.12F, 0.06F, 1.58F, 0.12F, UV_ROTOR_TIP, light);
        }
        poseStack.popPose();

        // 7. ОПУСКАЮЩИЙСЯ ТАКТИЧЕСКИЙ ТРОС ЭВАКУАЦИИ
        if (rope > 0.02F) {
            float ropeLen = rope * 10.8F;
            box(poseStack, vc, -0.09F, -ropeLen, -0.49F, 0.09F, 0.35F, -0.31F, UV_ROPE, light);
            // Нижняя петля-крепление на конце троса
            box(poseStack, vc, -0.26F, -ropeLen - 0.35F, -0.66F, 0.26F, -ropeLen, -0.14F, UV_ROTOR_TIP, bright);
        }

        // 8. ОГНИ КАБИНЫ И БАНО (FULL_BRIGHT)
        box(poseStack, vc, -0.55F, 2.28F, -0.8F, 0.55F, 2.36F, 0.8F, UV_LIGHT, bright);
        box(poseStack, vc,  1.72F, 1.55F, 0.9F,  1.92F, 1.80F, 1.25F, UV_RED, bright);
        box(poseStack, vc, -1.92F, 1.55F, 0.9F, -1.72F, 1.80F, 1.25F, UV_GREEN, bright);
        if ((entity.tickCount / 8) % 2 == 0) {
            box(poseStack, vc, -0.18F, 4.35F, -9.5F, 0.18F, 4.65F, -9.1F, UV_RED, bright);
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
