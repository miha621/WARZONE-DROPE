package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.entity.DropPlaneEntity;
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
 * Детализированный 3D-рендерер военного транспортника C-130 (Warzone):
 * - Длина ~26 блоков, размах крыльев 34 блока.
 * - Полностью проработанный ПРОХОДНОЙ грузовой отсек (пол с решёткой и жёлто-чёрной разметкой,
 *   ребристые стены, скамьи десанта, потолочные балки и освещение).
 * - Анимированная откидная задняя грузовая рампа на шарнирах.
 * - 4 турбовинтовых двигателя с быстро вращающимися 4-лопастными винтами.
 * - Светящиеся в темноте сигнальные лампы (КРАСНЫЙ -> ЗЕЛЁНЫЙ сигнал высадки),
 *   навигационные огни на концах крыльев и подсветка отсека.
 */
public class DropPlaneRenderer extends EntityRenderer<DropPlaneEntity> {
    public static final ResourceLocation PLANE_TEXTURE =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/c130_plane.png");

    // UV-зоны 512x512 атласа (в нормализованных координатах 0.0..1.0)
    private static final float[] UV_HULL = {0.01F, 0.01F, 0.24F, 0.24F};
    private static final float[] UV_INTERIOR = {0.26F, 0.01F, 0.49F, 0.24F};
    private static final float[] UV_FLOOR = {0.51F, 0.01F, 0.74F, 0.24F};
    private static final float[] UV_GLASS = {0.76F, 0.01F, 0.99F, 0.24F};
    private static final float[] UV_ENGINE = {0.01F, 0.29F, 0.24F, 0.49F};
    private static final float[] UV_PROP_TIP = {0.01F, 0.255F, 0.24F, 0.275F};
    private static final float[] UV_WING = {0.26F, 0.26F, 0.49F, 0.49F};
    private static final float[] UV_RED_LIGHT = {0.52F, 0.26F, 0.73F, 0.36F};
    private static final float[] UV_GREEN_LIGHT = {0.52F, 0.39F, 0.73F, 0.49F};
    private static final float[] UV_WHITE_LIGHT = {0.77F, 0.26F, 0.98F, 0.36F};
    private static final float[] UV_AMBER_LIGHT = {0.77F, 0.39F, 0.98F, 0.49F};
    private static final float[][] ENGINES = {
            {-12.0F, 3.10F, 3.2F},
            { -6.6F, 3.15F, 4.1F},
            {  6.6F, 3.15F, 4.1F},
            { 12.0F, 3.10F, 3.2F}
    };

    public DropPlaneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(DropPlaneEntity entity) {
        return PLANE_TEXTURE;
    }

    @Override
    public boolean shouldRender(DropPlaneEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        // Не рендерим огромный самолёт, пока идёт кат-сцена ракеты из бункера (экономит GPU!)
        return entity.getPhase() != DropPlaneEntity.PHASE_MISSILE_CUTSCENE;
    }

    @Override
    public void render(DropPlaneEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        float time = entity.tickCount + partialTick;
        float rampOpen = Mth.lerp(partialTick, entity.prevRampOpen, entity.smoothRampOpen);
        boolean green = entity.isGreenLight();

        poseStack.pushPose();
        // Выравниваем локальную ось +Z модели строго вдоль направления полёта самолёта
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        // Живая плавная аэродинамика самолёта в полёте (лёгкое покачивание крыльев и воздушная волна)
        boolean airborne = entity.getPhase() != DropPlaneEntity.PHASE_BOARDING;
        if (airborne) {
            float airWaveY = Mth.sin(time * 0.055F) * 0.16F + Mth.cos(time * 0.095F) * 0.06F;
            poseStack.translate(0.0F, airWaveY, 0.0F);
        }
        float smoothPitch = Mth.lerp(partialTick, entity.prevPitchDeg, entity.smoothPitchDeg)
                + (airborne ? Mth.sin(time * 0.048F) * 0.55F : 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(smoothPitch));
        float roll = airborne ? (Mth.sin(time * 0.042F) * 1.65F + Mth.cos(time * 0.078F) * 0.45F) : 0.0F;
        poseStack.mulPose(Axis.ZP.rotationDegrees(roll));

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(PLANE_TEXTURE));
        int light = Math.max(packedLight, LightTexture.pack(10, 14));

        // =====================================================================
        // 1. ГРУЗОВОЙ ОТСЕК (ПОЛЫЙ ВНУТРИ: ПОЛ, СТЕНЫ, ПОТОЛОК, РЕБРА, СКАМЬИ)
        //    Внутреннее пространство: X = -2.3..+2.3, Y = 0.0..3.8, Z = -6.0..+6.5
        // =====================================================================
        // Пол грузового отсека (металлическая решётка + жёлто-чёрные полосы)
        box(poseStack, vc, -2.55F, -0.35F, -6.0F, 2.55F, 0.02F, 6.8F, UV_FLOOR, light);
        // Левая и правая внешние/внутренние бортовые стены
        box(poseStack, vc, -2.70F, 0.0F, -6.0F, -2.30F, 3.85F, 6.8F, UV_INTERIOR, light);
        box(poseStack, vc,  2.30F, 0.0F, -6.0F,  2.70F, 3.85F, 6.8F, UV_INTERIOR, light);
        // Внешняя обшивка бортов
        box(poseStack, vc, -2.76F, -0.25F, -6.0F, -2.68F, 4.10F, 6.8F, UV_HULL, light);
        box(poseStack, vc,  2.68F, -0.25F, -6.0F,  2.76F, 4.10F, 6.8F, UV_HULL, light);
        // Верхняя крыша фюзеляжа (потолок отсека)
        box(poseStack, vc, -2.65F, 3.80F, -6.2F, 2.65F, 4.35F, 6.8F, UV_HULL, light);
        // Передняя переборка между грузовым отсеком и кабиной пилотов
        box(poseStack, vc, -2.40F, 0.0F, 6.45F, 2.40F, 3.85F, 6.85F, UV_INTERIOR, light);

        // Внутренние силовые шпангоуты (рёбра жёсткости) и десантные скамьи
        for (float z = -5.0F; z <= 5.5F; z += 2.6F) {
            box(poseStack, vc, -2.32F, 0.02F, z - 0.14F, -2.08F, 3.80F, z + 0.14F, UV_ENGINE, light);
            box(poseStack, vc,  2.08F, 0.02F, z - 0.14F,  2.32F, 3.80F, z + 0.14F, UV_ENGINE, light);
            box(poseStack, vc, -2.10F, 3.55F, z - 0.14F,  2.10F, 3.80F, z + 0.14F, UV_ENGINE, light);
        }
        // Скамьи вдоль бортов
        box(poseStack, vc, -2.28F, 0.52F, -4.6F, -1.75F, 0.68F, 5.2F, UV_ENGINE, light);
        box(poseStack, vc,  1.75F, 0.52F, -4.6F,  2.28F, 0.68F, 5.2F, UV_ENGINE, light);

        // Задняя верхняя створка люка
        box(poseStack, vc, -2.35F, 3.55F, -9.2F, 2.35F, 4.25F, -6.0F, UV_HULL, light);

        // =====================================================================
        // 2. АНИМИРОВАННАЯ ОТКИДНАЯ ЗАДНЯЯ ГРУЗОВАЯ РАМПА (ШАРНИР В Z = -6.0)
        // =====================================================================
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, -6.0F);
        // Закрыто (+24° вверх), Открыто (-22° вниз как трамплин для прыжка!)
        float rampAngle = Mth.lerp(rampOpen, 28.0F, -20.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(rampAngle));
        box(poseStack, vc, -2.25F, -0.22F, -4.2F, 2.25F, 0.06F, 0.05F, UV_FLOOR, light);
        // Боковые бортики рампы
        box(poseStack, vc, -2.25F, 0.04F, -4.1F, -2.05F, 0.35F, 0.0F, UV_ENGINE, light);
        box(poseStack, vc,  2.05F, 0.04F, -4.1F,  2.25F, 0.35F, 0.0F, UV_ENGINE, light);
        poseStack.popPose();

        // =====================================================================
        // 3. НОСОВАЯ ЧАСТЬ И КАБИНА ПИЛОТОВ C-130 (Z = +6.8 .. +13.2)
        // =====================================================================
        box(poseStack, vc, -2.45F, -0.25F, 6.8F, 2.45F, 3.85F, 9.6F, UV_HULL, light);
        box(poseStack, vc, -2.15F, 1.95F, 9.5F, 2.15F, 3.35F, 10.6F, UV_GLASS, light); // Лобовое стекло кабины
        box(poseStack, vc, -2.05F, 0.05F, 9.6F, 2.05F, 2.10F, 11.9F, UV_HULL, light);
        box(poseStack, vc, -1.35F, 0.35F, 11.9F, 1.35F, 1.85F, 13.3F, UV_ENGINE, light); // Радарный обтекатель носа

        // Обтекатели шасси по бокам нижней части фюзеляжа (фирменная деталь C-130!)
        box(poseStack, vc, -3.35F, -0.55F, -3.5F, -2.65F, 1.15F, 3.2F, UV_HULL, light);
        box(poseStack, vc,  2.65F, -0.55F, -3.5F,  3.35F, 1.15F, 3.2F, UV_HULL, light);

        // =====================================================================
        // 4. ХВОСТОВАЯ БАЛКА И ВЫСОКИЙ КИЛЬ (Z = -6.0 .. -15.5)
        // =====================================================================
        box(poseStack, vc, -2.10F, 2.15F, -11.5F, 2.10F, 4.15F, -6.0F, UV_HULL, light);
        box(poseStack, vc, -1.35F, 2.85F, -15.4F, 1.35F, 4.10F, -11.5F, UV_HULL, light);
        // Вертикальный хвостовой киль
        box(poseStack, vc, -0.35F, 4.05F, -15.2F, 0.35F, 9.85F, -10.8F, UV_WING, light);
        box(poseStack, vc, -0.30F, 4.05F, -10.8F, 0.30F, 6.25F, -7.8F, UV_HULL, light);
        // Горизонтальные хвостовые стабилизаторы
        box(poseStack, vc, -6.8F, 3.35F, -15.1F, 6.8F, 3.80F, -12.4F, UV_WING, light);

        // =====================================================================
        // 5. ВЫСОКОРАСПОЛОЖЕННЫЕ КРЫЛЬЯ (РАЗМАХ 34 БЛОКА) И 4 ТУРБОВИНТА
        // =====================================================================
        // Центроплан крыла (над грузовым отсеком)
        box(poseStack, vc, -8.5F, 3.55F, -0.6F, 8.5F, 4.28F, 4.2F, UV_WING, light);
        // Внешние консоли крыльев (сужаются к концам)
        box(poseStack, vc, -17.0F, 3.62F, -0.2F, -8.5F, 4.12F, 3.2F, UV_WING, light);
        box(poseStack, vc,   8.5F, 3.62F, -0.2F,  17.0F, 4.12F, 3.2F, UV_WING, light);

        // 4 мотогондолы турбовинтовых двигателей + быстро вращающиеся 4-лопастные винты!
        for (int e = 0; e < ENGINES.length; e++) {
            float ex = ENGINES[e][0];
            float ey = ENGINES[e][1];
            float ez = ENGINES[e][2];

            // Гондола двигателя под крылом
            box(poseStack, vc, ex - 0.72F, ey - 0.65F, ez - 3.6F, ex + 0.72F, ey + 0.65F, ez + 0.65F, UV_ENGINE, light);
            // Кок винта
            box(poseStack, vc, ex - 0.34F, ey - 0.34F, ez + 0.65F, ex + 0.34F, ey + 0.34F, ez + 1.35F, UV_HULL, light);

            // Вращающиеся 4 лопасти винта
            poseStack.pushPose();
            poseStack.translate(ex, ey, ez + 1.05F);
            float rpm = (entity.getPhase() == DropPlaneEntity.PHASE_BOARDING) ? 18.0F : 54.0F;
            float spin = time * rpm + e * 27.0F;
            poseStack.mulPose(Axis.ZP.rotationDegrees(spin));
            for (int b = 0; b < 4; b++) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
                box(poseStack, vc, -0.14F, 0.25F, -0.06F, 0.14F, 1.95F, 0.06F, UV_ENGINE, light);
                box(poseStack, vc, -0.15F, 1.95F, -0.06F, 0.15F, 2.25F, 0.06F, UV_PROP_TIP, light);
            }
            poseStack.popPose();
        }

        // =====================================================================
        // 6. СВЕТЯЩИЕСЯ ЭМИССИВНЫЕ ОГНИ (FULL_BRIGHT): ЛАМПА ПРЫЖКА, ПОДСВЕТКА ОТСЕКА, БАНО
        // =====================================================================
        int bright = LightTexture.FULL_BRIGHT;

        // Главная сигнальная лампа высадки над задней рампой (МИГАЮЩИЙ КРАСНЫЙ -> ЯРКИЙ ЗЕЛЁНЫЙ!)
        boolean redBlink = (entity.tickCount / 6) % 2 == 0;
        if (green) {
            box(poseStack, vc, -0.85F, 3.22F, -5.95F, 0.85F, 3.55F, -5.60F, UV_GREEN_LIGHT, bright);
            box(poseStack, vc, -2.28F, 2.55F, -5.50F, -2.18F, 3.15F, -4.90F, UV_GREEN_LIGHT, bright);
            box(poseStack, vc,  2.18F, 2.55F, -5.50F,  2.28F, 3.15F, -4.90F, UV_GREEN_LIGHT, bright);
        } else if (redBlink) {
            box(poseStack, vc, -0.85F, 3.22F, -5.95F, 0.85F, 3.55F, -5.60F, UV_RED_LIGHT, bright);
            box(poseStack, vc, -2.28F, 2.55F, -5.50F, -2.18F, 3.15F, -4.90F, UV_RED_LIGHT, bright);
            box(poseStack, vc,  2.18F, 2.55F, -5.50F,  2.28F, 3.15F, -4.90F, UV_RED_LIGHT, bright);
        }

        // Потолочные лампы освещения внутри грузового отсека
        float[] stripUv = green ? UV_WHITE_LIGHT : UV_AMBER_LIGHT;
        for (float z = -3.8F; z <= 4.2F; z += 2.6F) {
            box(poseStack, vc, -0.45F, 3.72F, z - 0.65F, 0.45F, 3.79F, z + 0.65F, stripUv, bright);
        }

        // Бортовые аэронавигационные огни (БАНО): красный слева (+X), зелёный справа (-X), белый строб на хвосте
        box(poseStack, vc,  16.95F, 3.72F, 1.1F,  17.25F, 4.02F, 1.8F, UV_RED_LIGHT, bright);
        box(poseStack, vc, -17.25F, 3.72F, 1.1F, -16.95F, 4.02F, 1.8F, UV_GREEN_LIGHT, bright);
        if ((entity.tickCount / 10) % 2 == 0) {
            box(poseStack, vc, -0.22F, 9.82F, -13.6F, 0.22F, 10.18F, -13.1F, UV_WHITE_LIGHT, bright);
        }

        poseStack.popPose();
    }

    private static void box(PoseStack poseStack, VertexConsumer vc,
                            float x1, float y1, float z1,
                            float x2, float y2, float z2,
                            float[] uv, int light) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];

        // Bottom (-Y)
        quad(vc, m, n, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, u0, v0, u1, v1, light, 0, -1, 0);
        // Top (+Y)
        quad(vc, m, n, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, u0, v0, u1, v1, light, 0, 1, 0);
        // North (-Z)
        quad(vc, m, n, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, u0, v0, u1, v1, light, 0, 0, -1);
        // South (+Z)
        quad(vc, m, n, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, u0, v0, u1, v1, light, 0, 0, 1);
        // West (-X)
        quad(vc, m, n, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, u0, v0, u1, v1, light, -1, 0, 0);
        // East (+X)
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
