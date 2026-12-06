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
 * Ультра-детализированный 3D-рендерер военного вертолёта эвакуации UH-60 Black Hawk (Warzone v2.8.0):
 * - Реалистичный многоступенчатый нос с оптической турелью FLIR, резаками проводов и прожектором.
 * - Панорамная кабина пилотов со светящейся зелёно-голубой приборной панелью.
 * - Открытая десантная кабина со сдвинутыми дверями на рельсах, бортовыми миниганами на стойках
 *   и 4 НАСТОЯЩИМИ 3D тактическими креслами (подушка ровно на y = 0.50, спинка, подголовник)!
 * - Двойные турбовальные двигатели с решётками охлаждения и выхлопами, детальная втулка винта
 *   с автоматом перекоса, стреловидный хвост с рулевым винтом и настоящее колёсное шасси Black Hawk!
 */
public class ExtractionHeliRenderer extends EntityRenderer<ExtractionHeliEntity> {
    public static final ResourceLocation TEX =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/extraction_heli.png");

    // 4x4 512x512 HD UV-зоны
    private static final float[] UV_HULL      = {0.01F, 0.01F, 0.24F, 0.24F};
    private static final float[] UV_GLASS     = {0.26F, 0.01F, 0.49F, 0.24F};
    private static final float[] UV_ENGINE    = {0.51F, 0.01F, 0.74F, 0.24F};
    private static final float[] UV_FLOOR     = {0.76F, 0.01F, 0.99F, 0.24F};
    private static final float[] UV_ROTOR_TIP = {0.01F, 0.255F, 0.24F, 0.285F};
    private static final float[] UV_ROTOR     = {0.01F, 0.305F, 0.24F, 0.49F};
    private static final float[] UV_SEAT      = {0.26F, 0.26F, 0.49F, 0.49F};
    private static final float[] UV_METAL     = {0.51F, 0.26F, 0.74F, 0.49F};
    private static final float[] UV_RUBBER    = {0.76F, 0.26F, 0.99F, 0.49F};
    private static final float[] UV_RED       = {0.02F, 0.52F, 0.23F, 0.73F};
    private static final float[] UV_GREEN     = {0.27F, 0.52F, 0.48F, 0.73F};
    private static final float[] UV_LIGHT     = {0.52F, 0.52F, 0.73F, 0.73F};
    private static final float[] UV_ROPE      = {0.77F, 0.52F, 0.98F, 0.73F};
    private static final float[] UV_DASHBOARD = {0.02F, 0.77F, 0.23F, 0.98F};

    // Координаты 4 тактических 3D-кресел (верх подушки СТРОГО на y = 0.50F -> совпадает с ExtractionHeliEntity!)
    private static final float[] SEAT_ROWS_Z = {0.55F, -0.85F};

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
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.09F) * 1.1F));

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEX));
        int light = Math.max(packedLight, LightTexture.pack(11, 15));
        int bright = LightTexture.FULL_BRIGHT;

        // =====================================================================
        // 1. ОТКРЫТАЯ ДЕСАНТНАЯ КАБИНА + 4 ТАКТИЧЕСКИХ 3D-КРЕСЛА (Z = -2.5 .. +2.2)
        // =====================================================================
        // Пол десантной кабины (верхняя плоскость y = 0.08F) + нижнее бронированное днище
        box(poseStack, vc, -1.78F, -0.22F, -2.55F, 1.78F,  0.08F, 2.25F, UV_FLOOR, light);
        box(poseStack, vc, -1.48F, -0.46F, -2.35F, 1.48F, -0.22F, 3.85F, UV_HULL, light);
        // Потолок кабины + задняя и передняя бронированные переборки
        box(poseStack, vc, -1.76F,  2.42F, -2.65F, 1.76F,  2.98F, 2.35F, UV_HULL, light);
        box(poseStack, vc, -1.72F,  0.08F, -2.62F, 1.72F,  2.44F, -2.22F, UV_HULL, light);
        box(poseStack, vc, -1.68F,  0.08F,  1.88F, 1.68F,  1.10F,  2.22F, UV_HULL, light);
        // Стойки открытых дверных проёмов + поручни
        box(poseStack, vc, -1.76F,  0.08F,  1.85F, -1.46F, 2.44F,  2.24F, UV_HULL, light);
        box(poseStack, vc,  1.46F,  0.08F,  1.85F,  1.76F, 2.44F,  2.24F, UV_HULL, light);
        box(poseStack, vc, -1.76F,  0.08F, -2.30F, -1.48F, 2.44F, -1.96F, UV_HULL, light);
        box(poseStack, vc,  1.48F,  0.08F, -2.30F,  1.76F, 2.44F, -1.96F, UV_HULL, light);
        // Сдвижные боковые двери, откаченные назад по внешним направляющим рельсам!
        box(poseStack, vc, -1.94F,  0.18F, -3.55F, -1.78F, 2.28F, -1.95F, UV_HULL, light);
        box(poseStack, vc, -1.96F,  1.25F, -3.35F, -1.77F, 2.02F, -2.18F, UV_GLASS, light);
        box(poseStack, vc,  1.78F,  0.18F, -3.55F,  1.94F, 2.28F, -1.95F, UV_HULL, light);
        box(poseStack, vc,  1.77F,  1.25F, -3.35F,  1.96F, 2.02F, -2.18F, UV_GLASS, light);
        // Внешние дверные рельсы
        box(poseStack, vc, -1.90F,  0.12F, -3.65F, -1.76F, 0.22F,  1.95F, UV_METAL, light);
        box(poseStack, vc,  1.76F,  0.12F, -3.65F,  1.90F, 0.22F,  1.95F, UV_METAL, light);

        // Центральный бронированный хребет-перегородка между левыми и правыми креслами
        box(poseStack, vc, -0.34F, 0.08F, -1.75F, 0.34F, 1.72F, 1.35F, UV_ENGINE, light);
        box(poseStack, vc, -0.22F, 1.72F, -1.55F, 0.22F, 2.42F, 1.15F, UV_METAL, light);

        // 4 НАСТОЯЩИХ 3D ТАКТИЧЕСКИХ КРЕСЛА (верх подушки СТРОГО на y = 0.50F!)
        for (float sz : SEAT_ROWS_Z) {
            // Правое кресло (игрок сидит на x = -0.84, лицом к правой двери -X)
            box(poseStack, vc, -1.16F, 0.36F, sz - 0.42F, -0.50F, 0.50F, sz + 0.42F, UV_SEAT, light);  // Подушка
            box(poseStack, vc, -0.52F, 0.50F, sz - 0.40F, -0.34F, 1.36F, sz + 0.40F, UV_SEAT, light);  // Спинка
            box(poseStack, vc, -0.50F, 1.36F, sz - 0.24F, -0.34F, 1.62F, sz + 0.24F, UV_RUBBER, light);// Подголовник
            box(poseStack, vc, -1.08F, 0.08F, sz - 0.34F, -0.96F, 0.36F, sz - 0.24F, UV_METAL, light); // Ножки
            box(poseStack, vc, -1.08F, 0.08F, sz + 0.24F, -0.96F, 0.36F, sz + 0.34F, UV_METAL, light);

            // Левое кресло (игрок сидит на x = +0.84, лицом к левой двери +X)
            box(poseStack, vc,  0.50F, 0.36F, sz - 0.42F,  1.16F, 0.50F, sz + 0.42F, UV_SEAT, light);  // Подушка
            box(poseStack, vc,  0.34F, 0.50F, sz - 0.40F,  0.52F, 1.36F, sz + 0.40F, UV_SEAT, light);  // Спинка
            box(poseStack, vc,  0.34F, 1.36F, sz - 0.24F,  0.50F, 1.62F, sz + 0.24F, UV_RUBBER, light);// Подголовник
            box(poseStack, vc,  0.96F, 0.08F, sz - 0.34F,  1.08F, 0.36F, sz - 0.24F, UV_METAL, light); // Ножки
            box(poseStack, vc,  0.96F, 0.08F, sz + 0.24F,  1.08F, 0.36F, sz + 0.34F, UV_METAL, light);
        }

        // Бортовые пулемёты M134 на поворотных стойках в передних проёмах (не мешают сидящим игрокам!)
        for (float sign : new float[]{-1.0F, 1.0F}) {
            float mx = sign * 1.66F;
            box(poseStack, vc, mx - 0.07F, 0.08F, 1.48F, mx + 0.07F, 1.15F, 1.62F, UV_METAL, light);
            box(poseStack, vc, mx - 0.14F, 1.10F, 1.32F, mx + 0.14F, 1.36F, 1.72F, UV_RUBBER, light);
            box(poseStack, vc, mx + (sign > 0 ? 0.12F : -0.95F), 1.17F, 1.46F,
                               mx + (sign > 0 ? 0.95F : -0.12F), 1.29F, 1.58F, UV_RUBBER, light);
        }

        // =====================================================================
        // 2. ОБТЕКАЕМЫЙ НОС, КАБИНА ПИЛОТОВ, ТУРЕЛЬ FLIR И ПРИБОРКА (Z = +2.2 .. +5.8)
        // =====================================================================
        box(poseStack, vc, -1.68F, -0.22F, 2.22F, 1.68F, 1.12F, 4.45F, UV_HULL, light);
        box(poseStack, vc, -1.42F, -0.05F, 4.45F, 1.42F, 0.98F, 5.25F, UV_HULL, light);
        box(poseStack, vc, -1.02F,  0.12F, 5.25F, 1.02F, 0.84F, 5.82F, UV_RUBBER, light);
        // Панорамные стёкла кабины пилотов + центральная стойка + верхняя крыша кабины
        box(poseStack, vc, -1.56F,  1.08F, 2.22F, 1.56F, 2.42F, 4.18F, UV_GLASS, light);
        box(poseStack, vc, -0.10F,  1.10F, 4.12F, 0.10F, 2.44F, 4.26F, UV_HULL, light);
        box(poseStack, vc, -1.50F,  2.36F, 2.22F, 1.50F, 2.74F, 3.65F, UV_HULL, light);
        // Светящаяся приборка MFD внутри кабины пилотов (FULL_BRIGHT!)
        box(poseStack, vc, -1.18F,  1.10F, 3.35F, 1.18F, 1.58F, 3.65F, UV_DASHBOARD, bright);
        // Подбородочная оптическая турель FLIR + верхний и нижний резаки проводов (WSPS) + носовой прожектор!
        box(poseStack, vc, -0.36F, -0.68F, 4.45F, 0.36F, -0.15F, 5.15F, UV_RUBBER, light);
        box(poseStack, vc, -0.18F, -0.52F, 5.12F, 0.18F, -0.26F, 5.24F, UV_GLASS, light);
        box(poseStack, vc, -0.05F,  2.72F, 3.05F, 0.05F,  3.28F, 3.45F, UV_METAL, light);
        box(poseStack, vc, -0.05F, -0.74F, 3.45F, 0.05F, -0.32F, 3.85F, UV_METAL, light);
        box(poseStack, vc, -0.24F,  0.18F, 5.76F, 0.24F,  0.54F, 5.90F, UV_LIGHT, bright);

        // =====================================================================
        // 3. ДВОЙНЫЕ ТУРБОВАЛЬНЫЕ ДВИГАТЕЛИ, ВЫХЛОПЫ И РЕДУКТОР (НА КРЫШЕ)
        // =====================================================================
        box(poseStack, vc, -1.12F, 2.95F, -2.35F,  1.12F, 3.72F, 1.65F, UV_HULL, light);
        // Левый и правый турбовальные двигатели с воздухозаборниками и ИК-глушителями выхлопа
        for (float side : new float[]{-1.38F, 1.38F}) {
            box(poseStack, vc, side - 0.44F, 2.72F, -2.25F, side + 0.44F, 3.55F, 1.45F, UV_ENGINE, light);
            box(poseStack, vc, side - 0.32F, 2.86F,  1.45F, side + 0.32F, 3.42F, 1.85F, UV_RUBBER, light);
            box(poseStack, vc, side - 0.36F, 2.82F, -2.85F, side + 0.36F, 3.44F, -2.25F, UV_RUBBER, light);
        }
        // Спутниковый купол на корме крыши
        box(poseStack, vc, -0.45F, 2.98F, -3.55F, 0.45F, 3.38F, -2.55F, UV_RUBBER, light);

        // =====================================================================
        // 4. ХВОСТОВАЯ БАЛКА, СТРЕЛОВИДНЫЙ КИЛЬ, СТАБИЛИЗАТОР И РУЛЕВОЙ ВИНТ
        // =====================================================================
        box(poseStack, vc, -0.82F, 1.15F, -5.80F, 0.82F, 2.48F, -2.50F, UV_HULL, light);
        box(poseStack, vc, -0.54F, 1.38F, -9.20F, 0.54F, 2.22F, -5.80F, UV_HULL, light);
        // Стреловидный хвостовой киль (ступенчатый наклон назад, как у UH-60!)
        box(poseStack, vc, -0.28F, 1.65F, -9.85F, 0.28F, 3.45F, -8.10F, UV_HULL, light);
        box(poseStack, vc, -0.24F, 3.45F, -10.45F, 0.24F, 4.78F, -8.75F, UV_HULL, light);
        // Горизонтальный хвостовой стабилизатор с законцовками
        box(poseStack, vc, -2.75F, 1.82F, -9.85F, 2.75F, 2.10F, -8.55F, UV_HULL, light);
        box(poseStack, vc, -2.84F, 1.62F, -9.85F, -2.72F, 2.30F, -8.60F, UV_RUBBER, light);
        box(poseStack, vc,  2.72F, 1.62F, -9.85F,  2.84F, 2.30F, -8.60F, UV_RUBBER, light);

        // =====================================================================
        // 5. КОЛЁСНОЕ ШАССИ BLACK HAWK (БОКОВЫЕ СТОЙКИ С КОЛЁСАМИ + ХВОСТОВОЕ КОЛЕСО)
        // =====================================================================
        for (float sign : new float[]{-1.0F, 1.0F}) {
            // Мощная боковая амортизационная стойка и подкос
            box(poseStack, vc, sign > 0 ? 1.55F : -2.25F, -0.45F, 1.20F,
                               sign > 0 ? 2.25F : -1.55F, -0.15F, 1.65F, UV_METAL, light);
            box(poseStack, vc, sign * 2.08F - 0.12F, -0.95F, 1.25F,
                               sign * 2.08F + 0.12F, -0.18F, 1.58F, UV_METAL, light);
            // Широкое авиационное резиновое колесо + металлический диск
            box(poseStack, vc, sign * 2.18F - 0.24F, -1.42F, 0.92F,
                               sign * 2.18F + 0.24F, -0.58F, 1.92F, UV_RUBBER, light);
            box(poseStack, vc, sign * 2.18F - 0.27F, -1.18F, 1.18F,
                               sign * 2.18F + 0.27F, -0.82F, 1.66F, UV_METAL, light);
            // Ступенька-подножка под открытой дверью десантного отсека
            box(poseStack, vc, sign > 0 ? 1.68F : -2.02F, -0.32F, -1.55F,
                               sign > 0 ? 2.02F : -1.68F, -0.18F,  0.85F, UV_METAL, light);
        }
        // Хвостовое колесо под килем
        box(poseStack, vc, -0.09F, 0.72F, -9.15F, 0.09F, 1.45F, -8.85F, UV_METAL, light);
        box(poseStack, vc, -0.18F, 0.35F, -9.35F, 0.18F, 0.85F, -8.68F, UV_RUBBER, light);

        // =====================================================================
        // 6. ГЛАВНЫЙ НЕСУЩИЙ ВИНТ (ВТУЛКА, АВТОМАТ ПЕРЕКОСА И 4 ДЛИННЫХ ЛОПАСТИ)
        // =====================================================================
        box(poseStack, vc, -0.26F, 3.72F, -0.26F, 0.26F, 4.45F, 0.26F, UV_METAL, light);
        box(poseStack, vc, -0.54F, 4.02F, -0.54F, 0.54F, 4.22F, 0.54F, UV_ENGINE, light); // Автомат перекоса
        box(poseStack, vc, -0.42F, 4.45F, -0.42F, 0.42F, 4.68F, 0.42F, UV_RUBBER, light); // Колпак втулки

        poseStack.pushPose();
        poseStack.translate(0.0F, 4.42F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 48.0F));
        for (int i = 0; i < 4; i++) {
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            box(poseStack, vc, -0.16F, -0.07F, 0.35F, 0.16F, 0.07F, 0.95F, UV_METAL, light);
            box(poseStack, vc, -0.24F, -0.05F, 0.95F, 0.24F, 0.05F, 6.75F, UV_ROTOR, light);
            box(poseStack, vc, -0.25F, -0.05F, 6.75F, 0.25F, 0.05F, 7.55F, UV_ROTOR_TIP, light);
        }
        poseStack.popPose();

        // Хвостовой 4-лопастный рулевой винт
        box(poseStack, vc, 0.22F, 3.45F, -9.62F, 0.62F, 3.85F, -9.22F, UV_METAL, light);
        poseStack.pushPose();
        poseStack.translate(0.58F, 3.65F, -9.42F);
        poseStack.mulPose(Axis.XP.rotationDegrees(time * 62.0F));
        for (int i = 0; i < 4; i++) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            box(poseStack, vc, -0.06F, 0.18F, -0.13F, 0.06F, 1.42F, 0.13F, UV_ROTOR, light);
            box(poseStack, vc, -0.06F, 1.42F, -0.13F, 0.06F, 1.68F, 0.13F, UV_ROTOR_TIP, light);
        }
        poseStack.popPose();

        // =====================================================================
        // 7. ЛЕБЁДКА И ОПУСКАЮЩИЙСЯ ТАКТИЧЕСКИЙ ТРОС ЭВАКУАЦИИ
        // =====================================================================
        box(poseStack, vc, -0.35F, 2.15F, -0.55F, 0.35F, 2.42F, -0.25F, UV_METAL, light);
        if (rope > 0.02F) {
            float ropeLen = rope * 10.8F;
            box(poseStack, vc, -0.09F, -ropeLen, -0.49F, 0.09F, 2.20F, -0.31F, UV_ROPE, light);
            box(poseStack, vc, -0.28F, -ropeLen - 0.36F, -0.68F, 0.28F, -ropeLen, -0.12F, UV_ROTOR_TIP, bright);
        }

        // =====================================================================
        // 8. ОГНИ КАБИНЫ, БАНО И ХВОСТОВОЙ СТРОБОСКОП (FULL_BRIGHT)
        // =====================================================================
        box(poseStack, vc, -0.58F, 2.36F, -0.90F, 0.58F, 2.43F, 0.90F, UV_LIGHT, bright);
        box(poseStack, vc,  1.76F, 1.65F,  1.05F, 1.98F, 1.90F, 1.40F, UV_RED, bright);
        box(poseStack, vc, -1.98F, 1.65F,  1.05F, -1.76F, 1.90F, 1.40F, UV_GREEN, bright);
        if ((entity.tickCount / 8) % 2 == 0) {
            box(poseStack, vc, -0.18F, 4.78F, -9.85F, 0.18F, 5.10F, -9.40F, UV_RED, bright);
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
