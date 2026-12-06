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
 * Рендерит:
 * 1. Военную подземную пусковую шахту бункера (бетонный оголовок, 2 раздвижные стальные бронестворки
 *    с жёлто-чёрной разметкой, тёмная глубокая шахта, мигающие красные сирены и огненное свечение зажигания).
 * 2. Саму 3D баллистическую газовую ракету с покадровой 60-240 FPS интерполяцией!
 */
public class GasMissileRenderer extends EntityRenderer<GasMissileEntity> {
    public static final ResourceLocation MISSILE_TEX =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/gas_missile.png");
    public static final ResourceLocation SILO_TEX =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/bunker_silo.png");

    // UV для ракеты
    private static final float[] UV_BODY = {0.02F, 0.02F, 0.48F, 0.48F};
    private static final float[] UV_WARHEAD = {0.52F, 0.02F, 0.98F, 0.48F};
    private static final float[] UV_FINS = {0.02F, 0.52F, 0.48F, 0.98F};
    private static final float[] UV_FLAME = {0.52F, 0.52F, 0.98F, 0.98F};

    // UV для шахты бункера
    private static final float[] UV_CONCRETE = {0.02F, 0.02F, 0.48F, 0.48F};
    private static final float[] UV_DOOR = {0.52F, 0.02F, 0.98F, 0.48F};
    private static final float[] UV_SHAFT = {0.02F, 0.52F, 0.48F, 0.98F};
    private static final float[] UV_RED_SIREN = {0.52F, 0.52F, 0.98F, 0.72F};
    private static final float[] UV_IGNITION_GLOW = {0.52F, 0.78F, 0.98F, 0.98F};

    public GasMissileRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public ResourceLocation getTextureLocation(GasMissileEntity entity) { return MISSILE_TEX; }

    @Override
    public boolean shouldRender(GasMissileEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(GasMissileEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float smoothAge = entity.clientAgeSmooth + partialTick;
        Vec3 interpEntPos = new Vec3(
                Mth.lerp(partialTick, entity.xo, entity.getX()),
                Mth.lerp(partialTick, entity.yo, entity.getY()),
                Mth.lerp(partialTick, entity.zo, entity.getZ())
        );

        int light = Math.max(packedLight, LightTexture.pack(12, 15));

        // =====================================================================
        // 1. 3D ПОДЗЕМНАЯ ШАХТА БУНКЕРА (ВСЕГДА ЗАКРЕПЛЕНА В ТОЧКЕ LAUNCH_POS)
        // =====================================================================
        renderBunkerSilo(entity, smoothAge, interpEntPos, poseStack, buffer, light);

        // =====================================================================
        // 2. 3D БАЛЛИСТИЧЕСКАЯ РАКЕТА (ПОКА НЕ ВЗОРВАЛАСЬ)
        // =====================================================================
        if (entity.isExploded()) return;

        Vec3 exactPos = entity.samplePosition(smoothAge);
        Vec3 delta = exactPos.subtract(interpEntPos);
        Vec3 vel = entity.sampleVelocity(smoothAge);

        double horiz = Math.hypot(vel.x, vel.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-vel.x, vel.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(vel.y, Math.max(0.001, horiz)));

        poseStack.pushPose();
        poseStack.translate(delta.x, delta.y, delta.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        if (smoothAge > GasMissileEntity.SILO_OPEN_TICKS) {
            poseStack.mulPose(Axis.ZP.rotationDegrees((smoothAge - GasMissileEntity.SILO_OPEN_TICKS) * 8.5F));
        }

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(MISSILE_TEX));

        // Корпус, красная боеголовка с зелёной газовой полосой и стабилизаторы
        box(poseStack, vc, -0.78F, -0.78F, -4.0F, 0.78F, 0.78F, 2.2F, UV_BODY, light);
        box(poseStack, vc, -0.68F, -0.68F, 2.2F, 0.68F, 0.68F, 4.0F, UV_WARHEAD, light);
        box(poseStack, vc, -0.44F, -0.44F, 4.0F, 0.44F, 0.44F, 5.1F, UV_WARHEAD, light);
        box(poseStack, vc, -0.22F, -0.22F, 5.1F, 0.22F, 0.22F, 5.8F, UV_WARHEAD, light);

        box(poseStack, vc, -0.10F, -2.05F, -4.2F, 0.10F, 2.05F, -2.2F, UV_FINS, light);
        box(poseStack, vc, -2.05F, -0.10F, -4.2F, 2.05F, 0.10F, -2.2F, UV_FINS, light);
        box(poseStack, vc, -0.58F, -0.58F, -4.65F, 0.58F, 0.58F, -4.0F, UV_FINS, light);

        // Огненный факел двигателя (разгорается с 22 тика перед стартом из шахты!)
        if (smoothAge >= 20.0F) {
            float power = Mth.clamp((smoothAge - 20.0F) / 18.0F, 0.25F, 1.0F);
            float flameLen = (2.8F + Mth.sin(smoothAge * 2.1F) * 0.55F) * power;
            box(poseStack, vc, -0.48F, -0.48F, -4.65F - flameLen, 0.48F, 0.48F, -4.65F, UV_FLAME, LightTexture.FULL_BRIGHT);
            box(poseStack, vc, -0.26F, -0.26F, -4.65F - flameLen * 1.5F, 0.26F, 0.26F, -4.65F - flameLen, UV_FLAME, LightTexture.FULL_BRIGHT);
        }

        poseStack.popPose();
    }

    private static void renderBunkerSilo(GasMissileEntity entity, float smoothAge, Vec3 interpEntPos,
                                         PoseStack poseStack, MultiBufferSource buffer, int light) {
        Vec3 launch = entity.getLaunchPos();
        Vec3 offset = launch.subtract(interpEntPos);
        float doorOpen = entity.getDoorOpenProgress(smoothAge);
        float slide = doorOpen * 2.55F;

        poseStack.pushPose();
        poseStack.translate(offset.x, offset.y, offset.z);

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(SILO_TEX));

        // 1. Массивный бетонный фундамент и стены оголовка бункера вокруг пусковой шахты (отверстие 4.4 x 4.4)
        // Северная и южная бетонные плиты
        box(poseStack, vc, -6.2F, -4.5F, -6.2F,  6.2F, 1.65F, -2.2F, UV_CONCRETE, light);
        box(poseStack, vc, -6.2F, -4.5F,  2.2F,  6.2F, 1.65F,  6.2F, UV_CONCRETE, light);
        // Западная и восточная бетонные плиты
        box(poseStack, vc, -6.2F, -4.5F, -2.2F, -2.2F, 1.65F,  2.2F, UV_CONCRETE, light);
        box(poseStack, vc,  2.2F, -4.5F, -2.2F,  6.2F, 1.65F,  2.2F, UV_CONCRETE, light);

        // Внутренние тёмные стенки и дно пусковой шахты
        box(poseStack, vc, -2.25F, -6.5F, -2.25F,  2.25F, -5.8F,  2.25F, UV_SHAFT, light);
        box(poseStack, vc, -2.28F, -6.0F, -2.28F,  2.28F,  1.60F, -2.18F, UV_SHAFT, light);
        box(poseStack, vc, -2.28F, -6.0F,  2.18F,  2.28F,  1.60F,  2.28F, UV_SHAFT, light);
        box(poseStack, vc, -2.28F, -6.0F, -2.20F, -2.18F,  1.60F,  2.20F, UV_SHAFT, light);
        box(poseStack, vc,  2.18F, -6.0F, -2.20F,  2.28F,  1.60F,  2.20F, UV_SHAFT, light);

        // Боковые бетонные кожухи направляющих рельсов для раздвижных бронестворок
        box(poseStack, vc, -5.9F, 1.65F, -2.85F, -2.35F, 2.35F, -2.25F, UV_CONCRETE, light);
        box(poseStack, vc, -5.9F, 1.65F,  2.25F, -2.35F, 2.35F,  2.85F, UV_CONCRETE, light);
        box(poseStack, vc,  2.35F, 1.65F, -2.85F,  5.9F, 2.35F, -2.25F, UV_CONCRETE, light);
        box(poseStack, vc,  2.35F, 1.65F,  2.25F,  5.9F, 2.35F,  2.85F, UV_CONCRETE, light);

        // 2. ДВЕ ТЯЖЁЛЫЕ РАЗДВИЖНЫЕ БРОНЕСТВОРКИ БУНКЕРА (плавно разъезжаются по ±X!)
        box(poseStack, vc, -2.45F - slide, 1.48F, -2.35F, -0.04F - slide, 2.02F, 2.35F, UV_DOOR, light);
        box(poseStack, vc,  0.04F + slide, 1.48F, -2.35F,  2.45F + slide, 2.02F, 2.35F, UV_DOOR, light);

        // 3. Бетонный командный пост / вентиляционная башня на краю бункера + антенна
        box(poseStack, vc, -5.6F, 1.65F, -5.6F, -3.2F, 3.65F, -3.4F, UV_CONCRETE, light);
        box(poseStack, vc, -4.65F, 3.65F, -4.65F, -4.35F, 6.8F, -4.35F, UV_SHAFT, light);

        // 4. Угловые стойки с мигающими красными пусковыми сиренами (FULL_BRIGHT)
        boolean blink = ((int) (smoothAge / 5.0F)) % 2 == 0;
        float[][] corners = {{-3.4F, -3.4F}, {3.4F, -3.4F}, {-3.4F, 3.4F}, {3.4F, 3.4F}};
        for (float[] c : corners) {
            box(poseStack, vc, c[0] - 0.35F, 1.65F, c[1] - 0.35F, c[0] + 0.35F, 2.55F, c[1] + 0.35F, UV_SHAFT, light);
            if (blink) {
                box(poseStack, vc, c[0] - 0.28F, 2.55F, c[1] - 0.28F, c[0] + 0.28F, 2.95F, c[1] + 0.28F, UV_RED_SIREN, LightTexture.FULL_BRIGHT);
            }
        }

        // 5. Яркое огненное свечение из глубины пусковой шахты при зажигании и выходе ракеты!
        if (smoothAge >= 20.0F && smoothAge <= 68.0F) {
            float glowY = Mth.lerp(Mth.clamp((smoothAge - 20.0F) / 25.0F, 0.0F, 1.0F), -2.5F, 1.05F);
            box(poseStack, vc, -1.95F, glowY - 0.3F, -1.95F, 1.95F, glowY + 0.3F, 1.95F, UV_IGNITION_GLOW, LightTexture.FULL_BRIGHT);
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
