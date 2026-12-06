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
 * Ультра-детализированный 3D-рендерер баллистической газовой ракеты и подземной шахты бункера:
 * - Ракета: многоступенчатый корпус с 4 внешними титановыми топливопроводами, жёлто-чёрное
 *   разделительное кольцо ступеней, блок авионики с мигающими телеметрическими LED, 4 передних
 *   руля управления, 4 светящиеся неоново-зелёные капсулы с токсичным газом вокруг боеголовки,
 *   коническая керамическая головная часть со шпилем-датчиком, 4 стреловидных хвостовых
 *   стабилизатора, колоколообразное сопло и 3-слойный пульсирующий плазменный факел!
 */
public class GasMissileRenderer extends EntityRenderer<GasMissileEntity> {
    public static final ResourceLocation MISSILE_TEX =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/gas_missile.png");
    public static final ResourceLocation SILO_TEX =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/bunker_silo.png");

    // 512x512 UV-зоны ракеты (нормализованные 0.0..1.0)
    private static final float[] UV_HULL       = {0.01F, 0.01F, 0.24F, 0.24F};
    private static final float[] UV_HAZARD     = {0.26F, 0.01F, 0.49F, 0.24F};
    private static final float[] UV_WARHEAD    = {0.51F, 0.01F, 0.74F, 0.24F};
    private static final float[] UV_NOSECONE   = {0.76F, 0.01F, 0.99F, 0.24F};
    private static final float[] UV_FINS       = {0.01F, 0.26F, 0.24F, 0.49F};
    private static final float[] UV_TITANIUM   = {0.26F, 0.26F, 0.49F, 0.49F};
    private static final float[] UV_GAS_TANK   = {0.51F, 0.26F, 0.74F, 0.49F};
    private static final float[] UV_LED_RED    = {0.76F, 0.26F, 0.86F, 0.34F};
    private static final float[] UV_LED_GREEN  = {0.88F, 0.26F, 0.98F, 0.34F};
    private static final float[] UV_FLAME      = {0.76F, 0.37F, 0.99F, 0.49F};

    // UV для шахты бункера
    private static final float[] UV_CONCRETE      = {0.02F, 0.02F, 0.48F, 0.48F};
    private static final float[] UV_DOOR          = {0.52F, 0.02F, 0.98F, 0.48F};
    private static final float[] UV_SHAFT         = {0.02F, 0.52F, 0.48F, 0.98F};
    private static final float[] UV_RED_SIREN     = {0.52F, 0.52F, 0.98F, 0.72F};
    private static final float[] UV_IGNITION_GLOW = {0.52F, 0.78F, 0.98F, 0.98F};
    private static final float[][] SILO_CORNERS = {{-3.4F, -3.4F}, {3.4F, -3.4F}, {-3.4F, 3.4F}, {3.4F, 3.4F}};

    public GasMissileRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
    @Override
    public ResourceLocation getTextureLocation(GasMissileEntity entity) { return MISSILE_TEX; }
    @Override
    public boolean shouldRender(GasMissileEntity entity, Frustum frustum, double x, double y, double z) { return true; }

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
        int bright = LightTexture.FULL_BRIGHT;

        // 1. 3D ПОДЗЕМНАЯ ШАХТА БУНКЕРА (рендерим только пока ракета не взорвалась, экономя GPU!)
        if (!entity.isExploded()) {
            renderBunkerSilo(entity, smoothAge, interpEntPos, poseStack, buffer, light);
        }

        if (entity.isExploded()) return;

        // 2. УЛЬТРА-ДЕТАЛИЗИРОВАННАЯ 3D БАЛЛИСТИЧЕСКАЯ ГАЗОВАЯ РАКЕТА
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
            poseStack.mulPose(Axis.ZP.rotationDegrees((smoothAge - GasMissileEntity.SILO_OPEN_TICKS) * 7.5F));
        }

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(MISSILE_TEX));

        // --- А. НИЖНЯЯ МАРШЕВАЯ СТУПЕНЬ (Z = -4.2 .. +0.4) ---
        box(poseStack, vc, -0.82F, -0.82F, -4.20F, 0.82F, 0.82F,  0.40F, UV_HULL, light);
        // Восьмигранное скругление корпуса (повёрнутый на 45° внутренний каркас для округлости!)
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F));
        box(poseStack, vc, -0.80F, -0.80F, -4.10F, 0.80F, 0.80F,  0.35F, UV_HULL, light);
        box(poseStack, vc, -0.74F, -0.74F,  1.25F, 0.74F, 0.74F,  3.15F, UV_WARHEAD, light);
        poseStack.popPose();

        // 4 внешних титановых топливопровода / кабельных желоба вдоль нижней ступени
        for (int i = 0; i < 4; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * 90.0F + 45.0F));
            box(poseStack, vc, -0.10F, 0.80F, -3.85F, 0.10F, 0.96F, 0.35F, UV_TITANIUM, light);
            // Крепёжные хомуты труб
            box(poseStack, vc, -0.14F, 0.78F, -2.80F, 0.14F, 0.99F, -2.60F, UV_FINS, light);
            box(poseStack, vc, -0.14F, 0.78F, -1.00F, 0.14F, 0.99F, -0.80F, UV_FINS, light);
            poseStack.popPose();
        }

        // --- Б. РАЗДЕЛИТЕЛЬНОЕ КОЛЬЦО СТУПЕНЕЙ (ЖЁЛТО-ЧЁРНЫЙ БИО-ПОЯС, Z = +0.40 .. +1.25) ---
        box(poseStack, vc, -0.88F, -0.88F, 0.40F, 0.88F, 0.88F, 1.25F, UV_HAZARD, light);
        // Мигающие телеметрические LED-маячки на кольце авионики
        boolean ledToggle = ((int) (smoothAge / 4.0F)) % 2 == 0;
        for (int i = 0; i < 4; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * 90.0F));
            box(poseStack, vc, -0.14F, 0.86F, 0.68F, 0.14F, 0.95F, 0.96F,
                    ((i % 2 == 0) ^ ledToggle) ? UV_LED_RED : UV_LED_GREEN, bright);
            poseStack.popPose();
        }

        // --- В. ХИМИЧЕСКАЯ БОЕГОЛОВКА СО СВЕТЯЩИМИСЯ КАПСУЛАМИ ЗЕЛЁНОГО ГАЗА (Z = +1.25 .. +3.35) ---
        box(poseStack, vc, -0.76F, -0.76F, 1.25F, 0.76F, 0.76F, 3.35F, UV_WARHEAD, light);
        // 4 светящихся неоново-зелёных резервуара токсичного газа по бокам боеголовки (FULL_BRIGHT!)
        for (int i = 0; i < 4; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * 90.0F));
            box(poseStack, vc, -0.34F, 0.70F, 1.52F, 0.34F, 0.84F, 3.05F, UV_GAS_TANK, bright);
            // Титановые силовые стяжки поверх капсул
            box(poseStack, vc, -0.40F, 0.72F, 1.44F, 0.40F, 0.88F, 1.58F, UV_TITANIUM, light);
            box(poseStack, vc, -0.40F, 0.72F, 2.20F, 0.40F, 0.88F, 2.34F, UV_TITANIUM, light);
            box(poseStack, vc, -0.40F, 0.72F, 2.98F, 0.40F, 0.88F, 3.12F, UV_TITANIUM, light);
            poseStack.popPose();
        }

        // --- Г. 4 ПЕРЕДНИХ РУЛЯ УПРАВЛЕНИЯ (КАНАРДЫ) ---
        for (int i = 0; i < 4; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * 90.0F + 45.0F));
            box(poseStack, vc, -0.05F, 0.76F, 2.65F, 0.05F, 1.38F, 3.25F, UV_FINS, light);
            box(poseStack, vc, -0.04F, 1.38F, 2.55F, 0.04F, 1.68F, 3.02F, UV_FINS, light);
            poseStack.popPose();
        }

        // --- Д. ОБТЕКАЕМАЯ МНОГОСТУПЕНЧАТАЯ ГОЛОВНАЯ ЧАСТЬ + ТЕРМОЩИТ + ШПИЛЬ-ДАТЧИК (Z = +3.35 .. +6.55) ---
        box(poseStack, vc, -0.62F, -0.62F, 3.35F, 0.62F, 0.62F, 4.35F, UV_WARHEAD, light);
        box(poseStack, vc, -0.46F, -0.46F, 4.35F, 0.46F, 0.46F, 5.15F, UV_NOSECONE, light);
        box(poseStack, vc, -0.28F, -0.28F, 5.15F, 0.28F, 0.28F, 5.82F, UV_NOSECONE, light);
        box(poseStack, vc, -0.10F, -0.10F, 5.82F, 0.10F, 0.10F, 6.55F, UV_TITANIUM, light);

        // --- Е. 4 СТРЕЛОВИДНЫХ ХВОСТОВЫХ СТАБИЛИЗАТОРА (ДЕЛЬТА-ПРОФИЛЬ) ---
        for (int i = 0; i < 4; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * 90.0F));
            box(poseStack, vc, -0.08F, 0.80F, -4.35F, 0.08F, 1.48F, -1.65F, UV_FINS, light);
            box(poseStack, vc, -0.07F, 1.48F, -4.45F, 0.07F, 2.08F, -2.45F, UV_FINS, light);
            box(poseStack, vc, -0.06F, 2.08F, -4.52F, 0.06F, 2.52F, -3.28F, UV_FINS, light);
            // Усиленная кромка стабилизатора
            box(poseStack, vc, -0.10F, 2.48F, -4.55F, 0.10F, 2.58F, -3.25F, UV_TITANIUM, light);
            poseStack.popPose();
        }

        // --- Ж. СОПЛО РЕАКТИВНОГО ДВИГАТЕЛЯ И 3-СЛОЙНЫЙ ПУЛЬСИРУЮЩИЙ ФАКЕЛ ---
        box(poseStack, vc, -0.66F, -0.66F, -4.65F, 0.66F, 0.66F, -4.20F, UV_TITANIUM, light);
        box(poseStack, vc, -0.78F, -0.78F, -5.18F, 0.78F, 0.78F, -4.65F, UV_NOSECONE, light);

        if (smoothAge >= 20.0F) {
            float power = Mth.clamp((smoothAge - 20.0F) / 18.0F, 0.25F, 1.0F);
            float pulse = Mth.sin(smoothAge * 2.4F) * 0.55F;
            float f1 = (2.8F + pulse) * power;
            float f2 = (4.6F + pulse * 1.4F) * power;
            float f3 = (6.4F + pulse * 1.8F) * power;

            // Внутреннее ослепительное горло сопла + 3 конуса реактивной струи (FULL_BRIGHT)
            box(poseStack, vc, -0.62F, -0.62F, -5.22F, 0.62F, 0.62F, -4.90F, UV_FLAME, bright);
            box(poseStack, vc, -0.56F, -0.56F, -5.18F - f1, 0.56F, 0.56F, -5.18F, UV_FLAME, bright);
            box(poseStack, vc, -0.36F, -0.36F, -5.18F - f2, 0.36F, 0.36F, -5.18F - f1, UV_FLAME, bright);
            box(poseStack, vc, -0.18F, -0.18F, -5.18F - f3, 0.18F, 0.18F, -5.18F - f2, UV_FLAME, bright);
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

        box(poseStack, vc, -6.2F, -4.5F, -6.2F,  6.2F, 1.65F, -2.2F, UV_CONCRETE, light);
        box(poseStack, vc, -6.2F, -4.5F,  2.2F,  6.2F, 1.65F,  6.2F, UV_CONCRETE, light);
        box(poseStack, vc, -6.2F, -4.5F, -2.2F, -2.2F, 1.65F,  2.2F, UV_CONCRETE, light);
        box(poseStack, vc,  2.2F, -4.5F, -2.2F,  6.2F, 1.65F,  2.2F, UV_CONCRETE, light);

        box(poseStack, vc, -2.25F, -6.5F, -2.25F,  2.25F, -5.8F,  2.25F, UV_SHAFT, light);
        box(poseStack, vc, -2.28F, -6.0F, -2.28F,  2.28F,  1.60F, -2.18F, UV_SHAFT, light);
        box(poseStack, vc, -2.28F, -6.0F,  2.18F,  2.28F,  1.60F,  2.28F, UV_SHAFT, light);
        box(poseStack, vc, -2.28F, -6.0F, -2.20F, -2.18F,  1.60F,  2.20F, UV_SHAFT, light);
        box(poseStack, vc,  2.18F, -6.0F, -2.20F,  2.28F,  1.60F,  2.20F, UV_SHAFT, light);

        box(poseStack, vc, -5.9F, 1.65F, -2.85F, -2.35F, 2.35F, -2.25F, UV_CONCRETE, light);
        box(poseStack, vc, -5.9F, 1.65F,  2.25F, -2.35F, 2.35F,  2.85F, UV_CONCRETE, light);
        box(poseStack, vc,  2.35F, 1.65F, -2.85F,  5.9F, 2.35F, -2.25F, UV_CONCRETE, light);
        box(poseStack, vc,  2.35F, 1.65F,  2.25F,  5.9F, 2.35F,  2.85F, UV_CONCRETE, light);

        box(poseStack, vc, -2.45F - slide, 1.48F, -2.35F, -0.04F - slide, 2.02F, 2.35F, UV_DOOR, light);
        box(poseStack, vc,  0.04F + slide, 1.48F, -2.35F,  2.45F + slide, 2.02F, 2.35F, UV_DOOR, light);

        box(poseStack, vc, -5.6F, 1.65F, -5.6F, -3.2F, 3.65F, -3.4F, UV_CONCRETE, light);
        box(poseStack, vc, -4.65F, 3.65F, -4.65F, -4.35F, 6.8F, -4.35F, UV_SHAFT, light);

        boolean blink = ((int) (smoothAge / 5.0F)) % 2 == 0;
        for (float[] c : SILO_CORNERS) {
            box(poseStack, vc, c[0] - 0.35F, 1.65F, c[1] - 0.35F, c[0] + 0.35F, 2.55F, c[1] + 0.35F, UV_SHAFT, light);
            if (blink) {
                box(poseStack, vc, c[0] - 0.28F, 2.55F, c[1] - 0.28F, c[0] + 0.28F, 2.95F, c[1] + 0.28F, UV_RED_SIREN, LightTexture.FULL_BRIGHT);
            }
        }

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
