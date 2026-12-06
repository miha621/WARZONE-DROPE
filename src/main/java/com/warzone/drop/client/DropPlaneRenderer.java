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
 * Ультра-детализированный 3D-рендерер военного транспортника C-130 Hercules (Warzone v2.8.0):
 * - Скошенный обтекаемый фюзеляж (верхние/нижние продольные скулы, обтекатели шасси с колёсами на полосе).
 * - Многоуровневый нос с радарным обтекателем, лобовыми и боковыми стёклами кабины, трубками Пито и фарами.
 * - Стреловидные крылья размахом 34 блока с закрылками, подкрыльевыми топливными баками и БАНО.
 * - 4 турбовинтовых двигателя с нижними воздухозаборниками, выхлопами, коками и 4-лопастными винтами.
 * - Киль с форкилем (плавным переходом от фюзеляжа), антенной РЭБ и стабилизаторами.
 * - Богатый проходной грузовой отсек: ребристые шпангоуты, красные нейлоновые скамьи десанта,
 *   потолочные тросы для карабинов, ящики снабжения, дверь кабины с приборкой и гидроцилиндры рампы!
 */
public class DropPlaneRenderer extends EntityRenderer<DropPlaneEntity> {
    public static final ResourceLocation PLANE_TEXTURE =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/c130_plane.png");

    // 512x512 HD UV-зоны (нормализованные 0.0..1.0; нижняя половина v=0.50..1.00 зарезервирована под парашют!)
    private static final float[] UV_HULL        = {0.01F, 0.01F, 0.24F, 0.12F};
    private static final float[] UV_INTERIOR    = {0.26F, 0.01F, 0.49F, 0.12F};
    private static final float[] UV_FLOOR       = {0.51F, 0.01F, 0.74F, 0.12F};
    private static final float[] UV_GLASS       = {0.76F, 0.01F, 0.99F, 0.12F};
    private static final float[] UV_DARK_TRIM   = {0.01F, 0.135F, 0.115F, 0.24F};
    private static final float[] UV_BENCH_RED   = {0.135F, 0.135F, 0.24F, 0.24F};
    private static final float[] UV_ENGINE      = {0.26F, 0.135F, 0.49F, 0.24F};
    private static final float[] UV_WING        = {0.51F, 0.135F, 0.74F, 0.24F};
    private static final float[] UV_CRATE       = {0.76F, 0.135F, 0.865F, 0.24F};
    private static final float[] UV_TITANIUM    = {0.885F, 0.135F, 0.99F, 0.24F};
    private static final float[] UV_PROP_TIP    = {0.01F, 0.255F, 0.115F, 0.275F};
    private static final float[] UV_PROP_BLADE  = {0.01F, 0.285F, 0.115F, 0.365F};
    private static final float[] UV_BULKHEAD    = {0.135F, 0.26F, 0.24F, 0.365F};
    private static final float[] UV_FUEL_TANK   = {0.26F, 0.26F, 0.49F, 0.365F};
    private static final float[] UV_RED_LIGHT   = {0.52F, 0.26F, 0.73F, 0.36F};
    private static final float[] UV_GREEN_LIGHT = {0.52F, 0.39F, 0.73F, 0.49F};
    private static final float[] UV_WHITE_LIGHT = {0.77F, 0.26F, 0.98F, 0.36F};
    private static final float[] UV_AMBER_LIGHT = {0.77F, 0.39F, 0.98F, 0.49F};

    private static final float[][] ENGINES = {
            {-12.0F, 3.05F, 3.15F},
            { -6.5F, 3.12F, 4.05F},
            {  6.5F, 3.12F, 4.05F},
            { 12.0F, 3.05F, 3.15F}
    };
    private static final float[] TANK_X = {-9.25F, 9.25F};

    public DropPlaneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(DropPlaneEntity entity) {
        return PLANE_TEXTURE;
    }

    @Override
    public boolean shouldRender(DropPlaneEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        return entity.getPhase() != DropPlaneEntity.PHASE_MISSILE_CUTSCENE;
    }

    @Override
    public void render(DropPlaneEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        float time = entity.tickCount + partialTick;
        float rampOpen = Mth.lerp(partialTick, entity.prevRampOpen, entity.smoothRampOpen);
        boolean green = entity.isGreenLight();
        boolean onRunway = entity.getPhase() == DropPlaneEntity.PHASE_BOARDING;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        boolean airborne = !onRunway;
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
        int bright = LightTexture.FULL_BRIGHT;

        // =====================================================================
        // 1. ПРОХОДНОЙ ГРУЗОВОЙ ОТСЕК И ОБТЕКАЕМЫЙ ФЮЗЕЛЯЖ (Z = -6.0 .. +6.8)
        // =====================================================================
        // Пол грузового отсека с решёткой, рельсами и нижней килевой обшивкой
        box(poseStack, vc, -2.55F, -0.32F, -6.0F, 2.55F, 0.02F, 6.8F, UV_FLOOR, light);
        box(poseStack, vc, -2.15F, -0.62F, -5.8F, 2.15F, -0.32F, 7.6F, UV_HULL, light);

        // Внутренние и внешние борта + скошенные верхние и нижние скулы фюзеляжа (восьмигранный профиль C-130!)
        box(poseStack, vc, -2.72F,  0.00F, -6.0F, -2.32F, 3.65F, 6.8F, UV_INTERIOR, light);
        box(poseStack, vc,  2.32F,  0.00F, -6.0F,  2.72F, 3.65F, 6.8F, UV_INTERIOR, light);
        box(poseStack, vc, -2.84F,  0.10F, -6.0F, -2.72F, 3.55F, 6.8F, UV_HULL, light);
        box(poseStack, vc,  2.72F,  0.10F, -6.0F,  2.84F, 3.55F, 6.8F, UV_HULL, light);
        // Верхние скруглённые плечи крыши и верхний обтекатель фюзеляжа
        box(poseStack, vc, -2.52F,  3.55F, -6.2F,  2.52F, 4.18F, 6.8F, UV_HULL, light);
        box(poseStack, vc, -1.95F,  4.18F, -6.8F,  1.95F, 4.55F, 6.6F, UV_HULL, light);
        // Спутниковый купол SATCOM и антенны на крыше фюзеляжа
        box(poseStack, vc, -0.58F,  4.55F,  2.4F,  0.58F, 4.88F, 4.1F, UV_DARK_TRIM, light);
        box(poseStack, vc, -0.06F,  4.55F, -3.4F,  0.06F, 5.25F, -2.8F, UV_TITANIUM, light);

        // Передняя переборка кабины с дверью, окошком и приборкой + ящики снабжения
        box(poseStack, vc, -2.35F,  0.02F,  6.45F, 2.35F, 3.70F, 6.80F, UV_BULKHEAD, light);
        box(poseStack, vc, -2.20F,  0.02F,  4.95F, -1.15F, 1.02F, 6.15F, UV_CRATE, light);
        box(poseStack, vc,  1.15F,  0.02F,  4.95F,  2.20F, 1.02F, 6.15F, UV_CRATE, light);
        box(poseStack, vc, -2.10F,  1.02F,  5.20F, -1.35F, 1.68F, 6.00F, UV_CRATE, light);

        // Внутренние арочные шпангоуты (рёбра жёсткости) + продольные потолочные тросы для прыжков
        for (float z = -5.0F; z <= 4.4F; z += 2.35F) {
            box(poseStack, vc, -2.34F, 0.02F, z - 0.14F, -2.10F, 3.62F, z + 0.14F, UV_ENGINE, light);
            box(poseStack, vc,  2.10F, 0.02F, z - 0.14F,  2.34F, 3.62F, z + 0.14F, UV_ENGINE, light);
            box(poseStack, vc, -2.15F, 3.42F, z - 0.14F,  2.15F, 3.68F, z + 0.14F, UV_ENGINE, light);
        }
        // Потолочные стальные тросы (static-line cables)
        box(poseStack, vc, -0.78F, 3.30F, -5.8F, -0.72F, 3.36F, 6.3F, UV_TITANIUM, light);
        box(poseStack, vc,  0.72F, 3.30F, -5.8F,  0.78F, 3.36F, 6.3F, UV_TITANIUM, light);

        // Красные нейлоновые откидные десантные скамьи со стальными стойками вдоль обоих бортов
        box(poseStack, vc, -2.28F, 0.52F, -4.8F, -1.72F, 0.66F, 4.6F, UV_BENCH_RED, light);
        box(poseStack, vc,  1.72F, 0.52F, -4.8F,  2.28F, 0.66F, 4.6F, UV_BENCH_RED, light);
        box(poseStack, vc, -2.30F, 0.66F, -4.8F, -2.20F, 1.55F, 4.6F, UV_BENCH_RED, light);
        box(poseStack, vc,  2.20F, 0.66F, -4.8F,  2.30F, 1.55F, 4.6F, UV_BENCH_RED, light);
        for (float z = -4.4F; z <= 4.4F; z += 2.2F) {
            box(poseStack, vc, -1.82F, 0.02F, z - 0.06F, -1.74F, 0.52F, z + 0.06F, UV_TITANIUM, light);
            box(poseStack, vc,  1.74F, 0.02F, z - 0.06F,  1.82F, 0.52F, z + 0.06F, UV_TITANIUM, light);
        }

        // Верхняя задняя створка грузового люка
        box(poseStack, vc, -2.32F, 3.45F, -9.4F, 2.32F, 4.22F, -6.0F, UV_HULL, light);

        // =====================================================================
        // 2. АНИМИРОВАННАЯ ЗАДНЯЯ ГРУЗОВАЯ РАМПА С ГИДРОПРИВОДАМИ (ШАРНИР Z = -6.0)
        // =====================================================================
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, -6.0F);
        float rampAngle = Mth.lerp(rampOpen, 28.0F, -20.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(rampAngle));
        box(poseStack, vc, -2.26F, -0.24F, -4.35F, 2.26F, 0.06F, 0.06F, UV_FLOOR, light);
        // Боковые бортики рампы и стальные петли
        box(poseStack, vc, -2.28F,  0.04F, -4.25F, -2.06F, 0.42F, 0.02F, UV_ENGINE, light);
        box(poseStack, vc,  2.06F,  0.04F, -4.25F,  2.28F, 0.42F, 0.02F, UV_ENGINE, light);
        box(poseStack, vc, -2.24F, -0.30F, -4.40F,  2.24F, -0.04F, -4.05F, UV_DARK_TRIM, light);
        // Титановые штоки гидроцилиндров по бокам рампы
        box(poseStack, vc, -2.20F,  0.42F, -2.20F, -2.08F, 1.55F, -2.05F, UV_TITANIUM, light);
        box(poseStack, vc,  2.08F,  0.42F, -2.20F,  2.20F, 1.55F, -2.05F, UV_TITANIUM, light);
        poseStack.popPose();

        // =====================================================================
        // 3. МНОГОУРОВНЕВЫЙ НОС И КАБИНА ПИЛОТОВ C-130 (Z = +6.8 .. +13.8)
        // =====================================================================
        box(poseStack, vc, -2.52F, -0.22F,  6.8F, 2.52F, 3.82F,  9.5F, UV_HULL, light);
        box(poseStack, vc, -2.05F,  3.82F,  6.8F, 2.05F, 4.28F,  9.1F, UV_HULL, light);
        // Панорамное лобовое и боковое остекление кабины (фирменный "фонарь" C-130)
        box(poseStack, vc, -2.18F,  2.02F,  9.45F, 2.18F, 3.35F, 10.65F, UV_GLASS, light);
        box(poseStack, vc, -2.56F,  2.08F,  7.75F, -2.42F, 3.22F, 9.45F, UV_GLASS, light);
        box(poseStack, vc,  2.42F,  2.08F,  7.75F,  2.56F, 3.22F, 9.45F, UV_GLASS, light);
        // Антибликовый козырёк перед лобовым стеклом + нижний ступенчатый нос
        box(poseStack, vc, -2.12F,  1.88F,  9.55F, 2.12F, 2.12F, 11.95F, UV_DARK_TRIM, light);
        box(poseStack, vc, -2.08F,  0.02F,  9.50F, 2.08F, 1.92F, 11.95F, UV_HULL, light);
        box(poseStack, vc, -1.65F,  0.22F, 11.95F, 1.65F, 1.82F, 13.05F, UV_HULL, light);
        // Чёрный радарный обтекатель носа + боковые трубки Пито
        box(poseStack, vc, -1.18F,  0.42F, 13.05F, 1.18F, 1.62F, 13.85F, UV_DARK_TRIM, light);
        box(poseStack, vc, -2.28F,  0.95F, 10.80F, -2.08F, 1.05F, 11.65F, UV_TITANIUM, light);
        box(poseStack, vc,  2.08F,  0.95F, 10.80F,  2.28F, 1.05F, 11.65F, UV_TITANIUM, light);

        // Фирменные боковые обтекатели шасси C-130 со скосами + выпущенные колёса на полосе!
        box(poseStack, vc, -3.55F, -0.58F, -3.6F, -2.72F, 1.18F,  3.4F, UV_HULL, light);
        box(poseStack, vc,  2.72F, -0.58F, -3.6F,  3.55F, 1.18F,  3.4F, UV_HULL, light);
        box(poseStack, vc, -3.35F, -0.45F,  3.4F, -2.72F, 0.85F,  4.8F, UV_HULL, light);
        box(poseStack, vc,  2.72F, -0.45F,  3.4F,  3.35F, 0.85F,  4.8F, UV_HULL, light);
        box(poseStack, vc, -3.30F, -0.45F, -4.8F, -2.72F, 0.80F, -3.6F, UV_HULL, light);
        box(poseStack, vc,  2.72F, -0.45F, -4.8F,  3.30F, 0.80F, -3.6F, UV_HULL, light);
        // Посадочные фары в передней кромке обтекателей шасси (FULL_BRIGHT!)
        box(poseStack, vc, -3.28F, -0.05F,  4.75F, -2.88F, 0.35F, 4.92F, UV_WHITE_LIGHT, bright);
        box(poseStack, vc,  2.88F, -0.05F,  4.75F,  3.28F, 0.35F, 4.92F, UV_WHITE_LIGHT, bright);

        if (onRunway) {
            // Выпущенные тандемные колёса основного шасси + передняя носовая стойка на полосе!
            for (float side : new float[]{-3.12F, 3.12F}) {
                box(poseStack, vc, side - 0.14F, -1.25F, -1.4F, side + 0.14F, -0.45F, -1.1F, UV_TITANIUM, light);
                box(poseStack, vc, side - 0.14F, -1.25F,  0.8F, side + 0.14F, -0.45F,  1.1F, UV_TITANIUM, light);
                box(poseStack, vc, side - 0.32F, -1.75F, -1.8F, side + 0.32F, -0.95F, -0.7F, UV_DARK_TRIM, light);
                box(poseStack, vc, side - 0.32F, -1.75F,  0.4F, side + 0.32F, -0.95F,  1.5F, UV_DARK_TRIM, light);
            }
            box(poseStack, vc, -0.14F, -1.35F, 10.2F, 0.14F, -0.10F, 10.5F, UV_TITANIUM, light);
            box(poseStack, vc, -0.35F, -1.75F,  9.9F, 0.35F, -1.05F, 10.8F, UV_DARK_TRIM, light);
        }

        // =====================================================================
        // 4. ХВОСТОВАЯ БАЛКА, ФОРКИЛЬ, ВЫСОКИЙ КИЛЬ И СТАБИЛИЗАТОРЫ (Z = -6.0 .. -16.2)
        // =====================================================================
        box(poseStack, vc, -2.18F, 1.95F, -11.4F, 2.18F, 4.18F, -6.0F, UV_HULL, light);
        box(poseStack, vc, -1.45F, 2.65F, -15.4F, 1.45F, 4.12F, -11.4F, UV_HULL, light);
        box(poseStack, vc, -0.82F, 3.05F, -16.3F, 0.82F, 3.95F, -15.4F, UV_DARK_TRIM, light);
        // Форкиль (плавный переход от крыши к высокому килю) + ступенчатый стреловидный киль + обтекатель РЭБ
        box(poseStack, vc, -0.32F, 4.12F, -10.8F, 0.32F,  5.65F, -7.2F, UV_HULL, light);
        box(poseStack, vc, -0.36F, 4.10F, -14.8F, 0.36F,  8.40F, -10.6F, UV_WING, light);
        box(poseStack, vc, -0.30F, 8.40F, -15.2F, 0.30F, 10.45F, -11.6F, UV_WING, light);
        box(poseStack, vc, -0.22F, 10.25F, -15.6F, 0.22F, 10.62F, -11.2F, UV_DARK_TRIM, light);
        // Сужающиеся горизонтальные стабилизаторы с рулями высоты
        box(poseStack, vc, -4.2F, 3.38F, -15.3F,  4.2F, 3.84F, -12.1F, UV_WING, light);
        box(poseStack, vc, -7.4F, 3.45F, -15.2F, -4.2F, 3.78F, -12.8F, UV_WING, light);
        box(poseStack, vc,  4.2F, 3.45F, -15.2F,  7.4F, 3.78F, -12.8F, UV_WING, light);

        // =====================================================================
        // 5. ВЫСОКОРАСПОЛОЖЕННЫЕ КРЫЛЬЯ (34 БЛОКА), ПОДВЕШЕННЫЕ БАКИ И 4 ТУРБОВИНТА
        // =====================================================================
        // Центроплан крыла + закрылки + передние противообледенительные кромки
        box(poseStack, vc,  -8.4F, 3.55F, -0.6F,   8.4F, 4.30F, 4.35F, UV_WING, light);
        box(poseStack, vc,  -8.4F, 3.65F,  4.35F,  8.4F, 4.12F, 4.62F, UV_DARK_TRIM, light);
        // Средние и внешние сужающиеся консоли крыльев
        box(poseStack, vc, -13.6F, 3.62F, -0.2F,  -8.4F, 4.18F, 3.55F, UV_WING, light);
        box(poseStack, vc,   8.4F, 3.62F, -0.2F,  13.6F, 4.18F, 3.55F, UV_WING, light);
        box(poseStack, vc, -17.4F, 3.70F,  0.2F, -13.6F, 4.08F, 2.75F, UV_WING, light);
        box(poseStack, vc,  13.6F, 3.70F,  0.2F,  17.4F, 4.08F, 2.75F, UV_WING, light);
        // Законцовки крыльев
        box(poseStack, vc, -17.9F, 3.72F,  0.5F, -17.4F, 4.06F, 2.45F, UV_DARK_TRIM, light);
        box(poseStack, vc,  17.4F, 3.72F,  0.5F,  17.9F, 4.06F, 2.45F, UV_DARK_TRIM, light);

        // 2 подкрыльевых подвесных топливных бака (визитная карточка C-130 Hercules!)
        for (float tx : TANK_X) {
            box(poseStack, vc, tx - 0.14F, 2.65F,  0.6F, tx + 0.14F, 3.62F, 2.8F, UV_ENGINE, light);
            box(poseStack, vc, tx - 0.56F, 1.82F, -0.4F, tx + 0.56F, 2.72F, 3.6F, UV_FUEL_TANK, light);
            box(poseStack, vc, tx - 0.38F, 1.98F,  3.6F, tx + 0.38F, 2.56F, 4.55F, UV_FUEL_TANK, light);
            box(poseStack, vc, tx - 0.34F, 2.02F, -1.2F, tx + 0.34F, 2.52F, -0.4F, UV_DARK_TRIM, light);
        }

        // 4 детализированных турбовинтовых двигателя (воздухозаборник, капот, выхлоп, кок и 4 лопасти!)
        for (int e = 0; e < ENGINES.length; e++) {
            float ex = ENGINES[e][0];
            float ey = ENGINES[e][1];
            float ez = ENGINES[e][2];

            // Основная мотогондола + верхний обтекатель к крылу
            box(poseStack, vc, ex - 0.76F, ey - 0.62F, ez - 3.75F, ex + 0.76F, ey + 0.68F, ez + 0.75F, UV_ENGINE, light);
            box(poseStack, vc, ex - 0.62F, ey + 0.45F, ez - 2.90F, ex + 0.62F, ey + 0.95F, ez + 0.35F, UV_HULL, light);
            // Нижний подбородочный воздухозаборник турбины + хвостовая выхлопная труба
            box(poseStack, vc, ex - 0.46F, ey - 0.98F, ez - 0.45F, ex + 0.46F, ey - 0.56F, ez + 0.85F, UV_DARK_TRIM, light);
            box(poseStack, vc, ex - 0.34F, ey - 0.32F, ez - 4.35F, ex + 0.34F, ey + 0.32F, ez - 3.75F, UV_DARK_TRIM, light);
            // Ступенчатый кок винта
            box(poseStack, vc, ex - 0.44F, ey - 0.44F, ez + 0.75F, ex + 0.44F, ey + 0.44F, ez + 1.28F, UV_TITANIUM, light);
            box(poseStack, vc, ex - 0.24F, ey - 0.24F, ez + 1.28F, ex + 0.24F, ey + 0.24F, ez + 1.72F, UV_DARK_TRIM, light);

            // Вращающиеся 4 лопасти винта
            poseStack.pushPose();
            poseStack.translate(ex, ey, ez + 1.12F);
            float rpm = onRunway ? 18.0F : 56.0F;
            float spin = time * rpm + e * 27.0F;
            poseStack.mulPose(Axis.ZP.rotationDegrees(spin));
            for (int b = 0; b < 4; b++) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
                box(poseStack, vc, -0.15F, 0.28F, -0.05F, 0.15F, 2.02F, 0.05F, UV_PROP_BLADE, light);
                box(poseStack, vc, -0.16F, 2.02F, -0.05F, 0.16F, 2.34F, 0.05F, UV_PROP_TIP, light);
            }
            poseStack.popPose();
        }

        // =====================================================================
        // 6. СВЕТЯЩИЕСЯ ОГНИ (FULL_BRIGHT): ЛАМПА ПРЫЖКА, ПОДСВЕТКА ОТСЕКА, БАНО
        // =====================================================================
        boolean redBlink = (entity.tickCount / 6) % 2 == 0;
        if (green) {
            box(poseStack, vc, -0.88F, 3.16F, -5.98F, 0.88F, 3.52F, -5.62F, UV_GREEN_LIGHT, bright);
            box(poseStack, vc, -2.30F, 2.50F, -5.50F, -2.18F, 3.12F, -4.90F, UV_GREEN_LIGHT, bright);
            box(poseStack, vc,  2.18F, 2.50F, -5.50F,  2.30F, 3.12F, -4.90F, UV_GREEN_LIGHT, bright);
        } else if (redBlink) {
            box(poseStack, vc, -0.88F, 3.16F, -5.98F, 0.88F, 3.52F, -5.62F, UV_RED_LIGHT, bright);
            box(poseStack, vc, -2.30F, 2.50F, -5.50F, -2.18F, 3.12F, -4.90F, UV_RED_LIGHT, bright);
            box(poseStack, vc,  2.18F, 2.50F, -5.50F,  2.30F, 3.12F, -4.90F, UV_RED_LIGHT, bright);
        }

        float[] stripUv = green ? UV_WHITE_LIGHT : UV_AMBER_LIGHT;
        for (float z = -3.8F; z <= 4.2F; z += 2.6F) {
            box(poseStack, vc, -0.45F, 3.56F, z - 0.65F, 0.45F, 3.63F, z + 0.65F, stripUv, bright);
        }

        // БАНО на законцовках крыльев + стробоскоп на вершине киля
        box(poseStack, vc,  17.85F, 3.74F, 1.0F,  18.12F, 4.04F, 1.75F, UV_RED_LIGHT, bright);
        box(poseStack, vc, -18.12F, 3.74F, 1.0F, -17.85F, 4.04F, 1.75F, UV_GREEN_LIGHT, bright);
        if ((entity.tickCount / 10) % 2 == 0) {
            box(poseStack, vc, -0.22F, 10.62F, -14.0F, 0.22F, 10.95F, -13.5F, UV_WHITE_LIGHT, bright);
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
