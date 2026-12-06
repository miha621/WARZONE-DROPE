package com.corvo.abilities.client.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

/**
 * Многослойная высокодетализированная 3D-модель полного комплекта брони Корво Аттано:
 * - Нагрудник: высокий дануоллский воротник с бордовой подкладкой и золотой каймой,
 *   стёганый жилет, двубортное пальто, тактическая перевязь с подсумками и флаконами Пьеро,
 *   многослойные наплечники, налокотники и кожаные наручи ассасина с пряжками.
 * - Поножи: поясной обвес с центральной латунной пряжкой Лорда-защитника, разрезные полы
 *   плаща с красной подкладкой и золотым кантом, набедренные ремни, подсумки и стальные наколенники.
 * - Сапоги: высокие тактические сапоги с 3 ремнями и пряжками, стальные щитки голени,
 *   усиленные стальные мыски и рифлёная бесшумная подошва.
 */
public class CorvoArmorModel extends HumanoidModel<LivingEntity> {

    // Координаты 64x64 зон текстурного атласа 256x256
    private static final int COAT_U = 0, COAT_V = 0;         // Тёмно-синее сукно пальто
    private static final int LEATHER_U = 64, LEATHER_V = 0;  // Чёрная потёртая кожа
    private static final int QUILT_U = 128, QUILT_V = 0;     // Стёганый жилет/поддоспешник
    private static final int CRIMSON_U = 192, CRIMSON_V = 0; // Бордовая имперская подкладка
    private static final int GOLD_U = 0, GOLD_V = 64;        // Состаренное золото/латунь
    private static final int STEEL_U = 64, STEEL_V = 64;     // Воронёная сталь
    private static final int POUCH_U = 128, POUCH_V = 64;    // Коричневая кожа сумок и ремней
    private static final int ELIXIR_U = 192, ELIXIR_V = 64;  // Бирюзовые флаконы Пьеро
    private static final int SOLE_U = 0, SOLE_V = 128;       // Тёмная рифлёная подошва
    private static final int SILVER_U = 128, SILVER_V = 128; // Серебряная отделка

    public CorvoArmorModel(ModelPart root) {
        super(root);
    }

    private static MeshDefinition createEmptyHumanoidMesh() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        return mesh;
    }

    // =========================================================================
    // 1. НАГРУДНИК: ПАЛЬТО ЛОРДА-ЗАЩИТНИКА, ВОРОТНИК, ПЕРЕВЯЗЬ, НАРУЧИ
    // =========================================================================
    public static LayerDefinition createChestplateLayer() {
        MeshDefinition mesh = createEmptyHumanoidMesh();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.getChild("body");
        PartDefinition rightArm = root.getChild("right_arm");
        PartDefinition leftArm = root.getChild("left_arm");

        // --- ОСНОВА ТОРСА: стёганый тактический жилет + суконное пальто ---
        body.addOrReplaceChild("quilted_undervest",
                CubeListBuilder.create().texOffs(QUILT_U, QUILT_V)
                        .addBox(-4.35F, 0.0F, -2.35F, 8.7F, 12.0F, 4.7F),
                PartPose.ZERO);

        // Бордовый имперский подклад на груди (виден в вырезе воротника)
        body.addOrReplaceChild("crimson_inner_plastron",
                CubeListBuilder.create().texOffs(CRIMSON_U, CRIMSON_V)
                        .addBox(-2.1F, 0.2F, -2.55F, 4.2F, 6.2F, 0.45F),
                PartPose.ZERO);

        // Левая и правая борта двубортного пальто
        body.addOrReplaceChild("coat_front_right",
                CubeListBuilder.create().texOffs(COAT_U, COAT_V)
                        .addBox(-4.55F, 0.1F, -2.72F, 3.6F, 11.7F, 0.85F),
                PartPose.ZERO);
        body.addOrReplaceChild("coat_front_left",
                CubeListBuilder.create().texOffs(COAT_U + 8, COAT_V)
                        .addBox(0.95F, 0.1F, -2.72F, 3.6F, 11.7F, 0.85F),
                PartPose.ZERO);

        // Наклонные отвороты (лацканы) пальто с золотым кантом
        body.addOrReplaceChild("lapel_right",
                CubeListBuilder.create().texOffs(COAT_U + 4, COAT_V + 16)
                        .addBox(-3.6F, 0.3F, -2.95F, 2.3F, 5.6F, 0.55F),
                PartPose.rotation(0.0F, 0.0F, -0.18F));
        body.addOrReplaceChild("lapel_left",
                CubeListBuilder.create().texOffs(COAT_U + 12, COAT_V + 16)
                        .addBox(1.3F, 0.3F, -2.95F, 2.3F, 5.6F, 0.55F),
                PartPose.rotation(0.0F, 0.0F, 0.18F));

        body.addOrReplaceChild("lapel_gold_trim_r",
                CubeListBuilder.create().texOffs(GOLD_U, GOLD_V)
                        .addBox(-1.45F, 0.35F, -3.05F, 0.38F, 5.6F, 0.35F),
                PartPose.rotation(0.0F, 0.0F, -0.18F));
        body.addOrReplaceChild("lapel_gold_trim_l",
                CubeListBuilder.create().texOffs(GOLD_U + 4, GOLD_V)
                        .addBox(1.07F, 0.35F, -3.05F, 0.38F, 5.6F, 0.35F),
                PartPose.rotation(0.0F, 0.0F, 0.18F));

        // Задняя часть пальто, боковины и рельефная спинная накладка
        body.addOrReplaceChild("coat_back",
                CubeListBuilder.create().texOffs(COAT_U + 16, COAT_V)
                        .addBox(-4.55F, 0.1F, 1.9F, 9.1F, 11.7F, 0.85F),
                PartPose.ZERO);
        body.addOrReplaceChild("coat_back_capelet",
                CubeListBuilder.create().texOffs(COAT_U, COAT_V + 20)
                        .addBox(-4.75F, 0.0F, 2.15F, 9.5F, 5.0F, 0.8F),
                PartPose.rotation(0.09F, 0.0F, 0.0F));
        body.addOrReplaceChild("coat_back_gold_hem",
                CubeListBuilder.create().texOffs(GOLD_U, GOLD_V + 10)
                        .addBox(-4.65F, 4.75F, 2.58F, 9.3F, 0.45F, 0.45F),
                PartPose.rotation(0.09F, 0.0F, 0.0F));
        body.addOrReplaceChild("coat_side_right",
                CubeListBuilder.create().texOffs(COAT_U + 20, COAT_V + 16)
                        .addBox(-4.62F, 0.2F, -2.35F, 0.75F, 11.6F, 4.7F),
                PartPose.ZERO);
        body.addOrReplaceChild("coat_side_left",
                CubeListBuilder.create().texOffs(COAT_U + 20, COAT_V + 16)
                        .addBox(3.87F, 0.2F, -2.35F, 0.75F, 11.6F, 4.7F),
                PartPose.ZERO);

        // --- ВЫСОКИЙ ДАНУОЛЛСКИЙ ВОРОТНИК-СТОЙКА (снаружи сукно, внутри бордовый бархат + золото) ---
        body.addOrReplaceChild("collar_back_outer",
                CubeListBuilder.create().texOffs(COAT_U, COAT_V + 28)
                        .addBox(-4.2F, -3.1F, 1.85F, 8.4F, 3.4F, 0.85F),
                PartPose.rotation(0.16F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar_back_crimson",
                CubeListBuilder.create().texOffs(CRIMSON_U, CRIMSON_V + 10)
                        .addBox(-3.9F, -2.95F, 1.55F, 7.8F, 3.1F, 0.45F),
                PartPose.rotation(0.16F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar_back_gold",
                CubeListBuilder.create().texOffs(GOLD_U, GOLD_V + 16)
                        .addBox(-4.3F, -3.25F, 1.75F, 8.6F, 0.42F, 1.0F),
                PartPose.rotation(0.16F, 0.0F, 0.0F));

        body.addOrReplaceChild("collar_right",
                CubeListBuilder.create().texOffs(COAT_U + 8, COAT_V + 28)
                        .addBox(-4.65F, -2.75F, -2.2F, 0.9F, 3.0F, 4.4F),
                PartPose.rotation(0.0F, 0.0F, -0.15F));
        body.addOrReplaceChild("collar_left",
                CubeListBuilder.create().texOffs(COAT_U + 8, COAT_V + 28)
                        .addBox(3.75F, -2.75F, -2.2F, 0.9F, 3.0F, 4.4F),
                PartPose.rotation(0.0F, 0.0F, 0.15F));

        // --- ТАКТИЧЕСКАЯ ПЕРЕВЯЗЬ (БАНДОЛЬЕРА) ЧЕРЕЗ ГРУДЬ + ПОДСУМКИ + ФЛАКОНЫ ПЬЕРО ---
        body.addOrReplaceChild("chest_bandolier_front",
                CubeListBuilder.create().texOffs(POUCH_U, POUCH_V)
                        .addBox(-1.1F, -0.2F, -3.02F, 1.85F, 12.6F, 0.65F),
                PartPose.rotation(0.0F, 0.0F, -0.52F));
        body.addOrReplaceChild("chest_bandolier_back",
                CubeListBuilder.create().texOffs(POUCH_U + 8, POUCH_V)
                        .addBox(-1.1F, -0.2F, 2.38F, 1.85F, 12.6F, 0.65F),
                PartPose.rotation(0.0F, 0.0F, 0.52F));

        // Массивная латунная пряжка на перевязи
        body.addOrReplaceChild("bandolier_buckle",
                CubeListBuilder.create().texOffs(GOLD_U + 12, GOLD_V)
                        .addBox(-1.45F, 3.9F, -3.28F, 1.75F, 1.55F, 0.55F),
                PartPose.rotation(0.0F, 0.0F, -0.52F));

        // Два светящихся бирюзовых флакона духовного бальзама Пьеро на груди
        body.addOrReplaceChild("elixir_vial_1",
                CubeListBuilder.create().texOffs(ELIXIR_U, ELIXIR_V)
                        .addBox(1.65F, 5.1F, -3.25F, 0.85F, 1.9F, 0.85F),
                PartPose.rotation(0.0F, 0.0F, -0.22F));
        body.addOrReplaceChild("elixir_cap_1",
                CubeListBuilder.create().texOffs(GOLD_U + 20, GOLD_V)
                        .addBox(1.75F, 4.7F, -3.15F, 0.65F, 0.45F, 0.65F),
                PartPose.rotation(0.0F, 0.0F, -0.22F));

        body.addOrReplaceChild("elixir_vial_2",
                CubeListBuilder.create().texOffs(ELIXIR_U + 8, ELIXIR_V)
                        .addBox(2.65F, 5.6F, -3.22F, 0.85F, 1.9F, 0.85F),
                PartPose.rotation(0.0F, 0.0F, -0.22F));
        body.addOrReplaceChild("elixir_cap_2",
                CubeListBuilder.create().texOffs(GOLD_U + 20, GOLD_V + 4)
                        .addBox(2.75F, 5.2F, -3.12F, 0.65F, 0.45F, 0.65F),
                PartPose.rotation(0.0F, 0.0F, -0.22F));

        // 4 латунные пуговицы двубортного пальто
        for (int i = 0; i < 3; i++) {
            float yPos = 6.2F + i * 1.45F;
            body.addOrReplaceChild("btn_r_" + i,
                    CubeListBuilder.create().texOffs(GOLD_U + 24, GOLD_V)
                            .addBox(-2.1F, yPos, -2.95F, 0.55F, 0.55F, 0.3F),
                    PartPose.ZERO);
            body.addOrReplaceChild("btn_l_" + i,
                    CubeListBuilder.create().texOffs(GOLD_U + 24, GOLD_V + 4)
                            .addBox(1.55F, yPos, -2.95F, 0.55F, 0.55F, 0.3F),
                    PartPose.ZERO);
        }

        // --- ТЯЖЁЛЫЙ ПОЯС АССАСИНА С ПОДСУМКАМИ НА ТАЛИИ ---
        body.addOrReplaceChild("waist_belt",
                CubeListBuilder.create().texOffs(LEATHER_U, LEATHER_V)
                        .addBox(-4.85F, 9.75F, -2.95F, 9.7F, 2.05F, 5.9F),
                PartPose.ZERO);
        body.addOrReplaceChild("waist_buckle_frame",
                CubeListBuilder.create().texOffs(GOLD_U, GOLD_V + 24)
                        .addBox(-1.45F, 9.55F, -3.25F, 2.9F, 2.45F, 0.55F),
                PartPose.ZERO);
        body.addOrReplaceChild("waist_buckle_emblem",
                CubeListBuilder.create().texOffs(STEEL_U, STEEL_V)
                        .addBox(-0.75F, 10.1F, -3.38F, 1.5F, 1.35F, 0.35F),
                PartPose.ZERO);

        // Боковые и задние тактические подсумки на поясе
        body.addOrReplaceChild("belt_pouch_front_r",
                CubeListBuilder.create().texOffs(POUCH_U, POUCH_V + 18)
                        .addBox(-4.45F, 9.4F, -3.55F, 2.1F, 2.55F, 1.05F),
                PartPose.ZERO);
        body.addOrReplaceChild("belt_pouch_clasp_r",
                CubeListBuilder.create().texOffs(GOLD_U + 8, GOLD_V + 24)
                        .addBox(-3.65F, 10.45F, -3.72F, 0.55F, 0.65F, 0.25F),
                PartPose.ZERO);

        body.addOrReplaceChild("belt_pouch_front_l",
                CubeListBuilder.create().texOffs(POUCH_U + 12, POUCH_V + 18)
                        .addBox(2.35F, 9.4F, -3.55F, 2.1F, 2.55F, 1.05F),
                PartPose.ZERO);
        body.addOrReplaceChild("belt_pouch_clasp_l",
                CubeListBuilder.create().texOffs(GOLD_U + 8, GOLD_V + 28)
                        .addBox(3.1F, 10.45F, -3.72F, 0.55F, 0.65F, 0.25F),
                PartPose.ZERO);

        body.addOrReplaceChild("belt_pouch_back",
                CubeListBuilder.create().texOffs(POUCH_U + 24, POUCH_V + 18)
                        .addBox(-2.6F, 9.3F, 2.65F, 5.2F, 2.65F, 1.2F),
                PartPose.ZERO);
        body.addOrReplaceChild("belt_pouch_back_buckle",
                CubeListBuilder.create().texOffs(GOLD_U + 16, GOLD_V + 24)
                        .addBox(-0.5F, 10.25F, 3.72F, 1.0F, 0.85F, 0.28F),
                PartPose.ZERO);

        // --- РУКИ: МНОГОСЛОЙНЫЕ НАПЛЕЧНИКИ, РУКАВА, НАЛОКОТНИКИ И НАРУЧИ ---
        buildArmDetails(rightArm, true);
        buildArmDetails(leftArm, false);

        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void buildArmDetails(PartDefinition arm, boolean isRight) {
        // Стандартный диапазон X: правая рука [-3..1], левая рука [-1..3]
        float xMin = isRight ? -3.0F : -1.0F;
        float outerSign = isRight ? -1.0F : 1.0F;

        // Базовый суконный рукав пальто
        arm.addOrReplaceChild("sleeve_base",
                CubeListBuilder.create().texOffs(COAT_U + 12, COAT_V + 12)
                        .addBox(xMin - 0.38F, -2.25F, -2.38F, 4.76F, 10.6F, 4.76F),
                PartPose.ZERO);

        // Верхний многослойный кожано-суконный наплечник с золотой окантовкой
        arm.addOrReplaceChild("pauldron_upper",
                CubeListBuilder.create().texOffs(LEATHER_U, LEATHER_V + 16)
                        .addBox(xMin - 0.85F, -2.65F, -2.75F, 5.7F, 3.2F, 5.5F),
                PartPose.rotation(0.0F, 0.0F, outerSign * 0.08F));
        arm.addOrReplaceChild("pauldron_gold_ridge",
                CubeListBuilder.create().texOffs(GOLD_U, GOLD_V + 34)
                        .addBox(xMin - 0.92F, 0.25F, -2.85F, 5.84F, 0.55F, 5.7F),
                PartPose.rotation(0.0F, 0.0F, outerSign * 0.08F));

        // Стальная пластина-накладка на внешнем плече + заклёпка
        float plateX = isRight ? (xMin - 1.05F) : (xMin + 4.35F);
        arm.addOrReplaceChild("pauldron_steel_plate",
                CubeListBuilder.create().texOffs(STEEL_U, STEEL_V + 14)
                        .addBox(plateX, -1.95F, -1.95F, 0.7F, 2.85F, 3.9F),
                PartPose.ZERO);

        // Защитный кожаный/стальной налокотник
        arm.addOrReplaceChild("elbow_guard",
                CubeListBuilder.create().texOffs(STEEL_U + 12, STEEL_V + 14)
                        .addBox(xMin - 0.55F, 2.7F, 1.85F, 5.1F, 2.25F, 0.95F),
                PartPose.ZERO);

        // Детализированный кожаный наруч ассасина с 3 ремнями и латунными пряжками
        arm.addOrReplaceChild("gauntlet_bracer",
                CubeListBuilder.create().texOffs(LEATHER_U + 16, LEATHER_V + 16)
                        .addBox(xMin - 0.58F, 5.05F, -2.58F, 5.16F, 4.95F, 5.16F),
                PartPose.ZERO);

        // Расклешённый отворот-манжета с бордовым и золотым акцентом
        arm.addOrReplaceChild("gauntlet_cuff_crimson",
                CubeListBuilder.create().texOffs(CRIMSON_U + 10, CRIMSON_V + 14)
                        .addBox(xMin - 0.72F, 4.75F, -2.72F, 5.44F, 0.95F, 5.44F),
                PartPose.ZERO);

        // 2 поперечных ремня наруча с пряжками
        for (int s = 0; s < 2; s++) {
            float yStrap = 6.2F + s * 1.75F;
            arm.addOrReplaceChild("gauntlet_strap_" + s,
                    CubeListBuilder.create().texOffs(POUCH_U, POUCH_V + 34)
                            .addBox(xMin - 0.68F, yStrap, -2.68F, 5.36F, 0.68F, 5.36F),
                    PartPose.ZERO);
            float buckleX = isRight ? (xMin - 0.85F) : (xMin + 4.45F);
            arm.addOrReplaceChild("gauntlet_buckle_" + s,
                    CubeListBuilder.create().texOffs(GOLD_U + 12, GOLD_V + 34)
                            .addBox(buckleX, yStrap - 0.1F, -0.45F, 0.4F, 0.9F, 0.9F),
                    PartPose.ZERO);
        }

        // На правой руке — серебряно-золотая накладка вокруг тыльной стороны кисти (рамка Метки Чужого)
        if (isRight) {
            arm.addOrReplaceChild("mark_hand_guard",
                    CubeListBuilder.create().texOffs(SILVER_U, SILVER_V)
                            .addBox(xMin - 0.62F, 8.85F, -1.65F, 0.45F, 1.35F, 3.3F),
                    PartPose.ZERO);
        }
    }

    // =========================================================================
    // 2. ПОНОЖИ: ПОЛЫ ПЛАЩА С КРАСНОЙ ПОДКЛАДКОЙ, ШТАНЫ, ПОДСУМКИ И НАКОЛЕННИКИ
    // =========================================================================
    public static LayerDefinition createLeggingsLayer() {
        MeshDefinition mesh = createEmptyHumanoidMesh();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.getChild("body");
        PartDefinition rightLeg = root.getChild("right_leg");
        PartDefinition leftLeg = root.getChild("left_leg");

        // Нижняя часть пояса / тазовая защита и золотой кант
        body.addOrReplaceChild("pelvis_guard",
                CubeListBuilder.create().texOffs(LEATHER_U, LEATHER_V + 32)
                        .addBox(-4.5F, 10.6F, -2.55F, 9.0F, 2.2F, 5.1F),
                PartPose.ZERO);
        body.addOrReplaceChild("pelvis_crimson_sash",
                CubeListBuilder.create().texOffs(CRIMSON_U, CRIMSON_V + 24)
                        .addBox(-4.62F, 11.4F, -2.65F, 9.24F, 1.15F, 5.3F),
                PartPose.ZERO);

        buildLegDetails(rightLeg, true);
        buildLegDetails(leftLeg, false);

        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void buildLegDetails(PartDefinition leg, boolean isRight) {
        float outerSign = isRight ? -1.0F : 1.0F;

        // Укреплённые тёмные тактические штаны
        leg.addOrReplaceChild("trousers_base",
                CubeListBuilder.create().texOffs(QUILT_U, QUILT_V + 24)
                        .addBox(-2.25F, 0.0F, -2.25F, 4.5F, 9.2F, 4.5F),
                PartPose.ZERO);

        // РАЗРЕЗНЫЕ ПОЛЫ ПЛАЩА КОРВО (внешняя суконная + внутренняя бордовая + золотой кант!)
        // Задняя длинная пола плаща
        leg.addOrReplaceChild("coattail_back_outer",
                CubeListBuilder.create().texOffs(COAT_U, COAT_V + 32)
                        .addBox(-2.35F, 0.0F, 2.05F, 4.7F, 8.8F, 0.65F),
                PartPose.rotation(0.08F, 0.0F, 0.0F));
        leg.addOrReplaceChild("coattail_back_crimson",
                CubeListBuilder.create().texOffs(CRIMSON_U + 16, CRIMSON_V + 24)
                        .addBox(-2.15F, 0.2F, 1.82F, 4.3F, 8.3F, 0.35F),
                PartPose.rotation(0.08F, 0.0F, 0.0F));
        leg.addOrReplaceChild("coattail_back_gold_hem",
                CubeListBuilder.create().texOffs(GOLD_U, GOLD_V + 42)
                        .addBox(-2.4F, 8.45F, 2.02F, 4.8F, 0.48F, 0.72F),
                PartPose.rotation(0.08F, 0.0F, 0.0F));

        // Боковая внешняя пола плаща
        float sideX = isRight ? -2.72F : 2.02F;
        leg.addOrReplaceChild("coattail_side_outer",
                CubeListBuilder.create().texOffs(COAT_U + 14, COAT_V + 32)
                        .addBox(sideX, 0.0F, -2.15F, 0.7F, 7.8F, 4.55F),
                PartPose.rotation(0.0F, 0.0F, outerSign * -0.07F));
        leg.addOrReplaceChild("coattail_side_gold_hem",
                CubeListBuilder.create().texOffs(GOLD_U + 14, GOLD_V + 42)
                        .addBox(sideX - 0.04F, 7.45F, -2.2F, 0.78F, 0.48F, 4.65F),
                PartPose.rotation(0.0F, 0.0F, outerSign * -0.07F));

        // Передний скошенный клапан полы
        float frontX = isRight ? -2.45F : 0.45F;
        leg.addOrReplaceChild("coattail_front_panel",
                CubeListBuilder.create().texOffs(COAT_U + 24, COAT_V + 32)
                        .addBox(frontX, 0.0F, -2.62F, 2.0F, 5.2F, 0.55F),
                PartPose.rotation(-0.06F, 0.0F, 0.0F));

        // Набедренный кожаный ремень с подсумком/кобурой (в стиле Survival Instinct)
        leg.addOrReplaceChild("thigh_strap",
                CubeListBuilder.create().texOffs(POUCH_U, POUCH_V + 42)
                        .addBox(-2.45F, 2.2F, -2.45F, 4.9F, 0.95F, 4.9F),
                PartPose.ZERO);

        float holsterX = isRight ? -3.15F : 2.25F;
        leg.addOrReplaceChild("thigh_holster_pouch",
                CubeListBuilder.create().texOffs(POUCH_U + 16, POUCH_V + 34)
                        .addBox(holsterX, 1.5F, -1.15F, 0.9F, 2.7F, 2.3F),
                PartPose.ZERO);
        leg.addOrReplaceChild("thigh_holster_buckle",
                CubeListBuilder.create().texOffs(GOLD_U + 24, GOLD_V + 42)
                        .addBox(holsterX + (isRight ? -0.12F : 0.72F), 2.3F, -0.35F, 0.3F, 0.75F, 0.7F),
                PartPose.ZERO);

        // Многослойный стальной наколенник с латунными заклёпками
        leg.addOrReplaceChild("knee_pad_base",
                CubeListBuilder.create().texOffs(LEATHER_U + 16, LEATHER_V + 36)
                        .addBox(-2.35F, 4.65F, -2.55F, 4.7F, 2.35F, 0.75F),
                PartPose.ZERO);
        leg.addOrReplaceChild("knee_pad_steel",
                CubeListBuilder.create().texOffs(STEEL_U, STEEL_V + 28)
                        .addBox(-1.75F, 4.9F, -2.92F, 3.5F, 1.85F, 0.65F),
                PartPose.ZERO);
        leg.addOrReplaceChild("knee_rivet_l",
                CubeListBuilder.create().texOffs(GOLD_U + 30, GOLD_V + 42)
                        .addBox(-1.45F, 5.55F, -3.05F, 0.45F, 0.45F, 0.25F),
                PartPose.ZERO);
        leg.addOrReplaceChild("knee_rivet_r",
                CubeListBuilder.create().texOffs(GOLD_U + 30, GOLD_V + 42)
                        .addBox(1.0F, 5.55F, -3.05F, 0.45F, 0.45F, 0.25F),
                PartPose.ZERO);
    }

    // =========================================================================
    // 3. САПОГИ: ВЫСОКИЕ ТАКТИЧЕСКИЕ САПОГИ С ЩИТКАМИ, РЕМНЯМИ И ПРОТЕКТОРОМ
    // =========================================================================
    public static LayerDefinition createBootsLayer() {
        MeshDefinition mesh = createEmptyHumanoidMesh();
        PartDefinition root = mesh.getRoot();

        buildBootDetails(root.getChild("right_leg"), true);
        buildBootDetails(root.getChild("left_leg"), false);

        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void buildBootDetails(PartDefinition leg, boolean isRight) {
        // Высокое кожаное голенище
        leg.addOrReplaceChild("boot_shaft",
                CubeListBuilder.create().texOffs(LEATHER_U, LEATHER_V + 18)
                        .addBox(-2.45F, 6.2F, -2.45F, 4.9F, 5.55F, 4.9F),
                PartPose.ZERO);

        // Верхний кожаный отворот сапога
        leg.addOrReplaceChild("boot_cuff",
                CubeListBuilder.create().texOffs(POUCH_U, POUCH_V + 24)
                        .addBox(-2.62F, 5.95F, -2.62F, 5.24F, 1.05F, 5.24F),
                PartPose.ZERO);

        // Стальной щиток голени (спереди)
        leg.addOrReplaceChild("boot_shin_plate",
                CubeListBuilder.create().texOffs(STEEL_U, STEEL_V + 34)
                        .addBox(-1.85F, 6.8F, -2.78F, 3.7F, 3.35F, 0.55F),
                PartPose.ZERO);

        // 2 поперечных ремня сапога с боковыми латунными пряжками
        float buckleX = isRight ? -2.85F : 2.52F;
        for (int i = 0; i < 2; i++) {
            float yStrap = 7.45F + i * 1.65F;
            leg.addOrReplaceChild("boot_strap_" + i,
                    CubeListBuilder.create().texOffs(POUCH_U + 12, POUCH_V + 42)
                            .addBox(-2.62F, yStrap, -2.62F, 5.24F, 0.62F, 5.24F),
                    PartPose.ZERO);
            leg.addOrReplaceChild("boot_buckle_" + i,
                    CubeListBuilder.create().texOffs(GOLD_U + 18, GOLD_V + 34)
                            .addBox(buckleX, yStrap - 0.1F, -0.45F, 0.35F, 0.85F, 0.9F),
                    PartPose.ZERO);
        }

        // Усиленный стальной мысок ботинка (выступает вперёд для выразительного силуэта)
        leg.addOrReplaceChild("boot_toe_box",
                CubeListBuilder.create().texOffs(LEATHER_U + 20, LEATHER_V + 18)
                        .addBox(-2.45F, 10.1F, -3.35F, 4.9F, 1.75F, 1.35F),
                PartPose.ZERO);
        leg.addOrReplaceChild("boot_steel_toecap",
                CubeListBuilder.create().texOffs(STEEL_U + 16, STEEL_V + 34)
                        .addBox(-2.05F, 10.35F, -3.55F, 4.1F, 1.35F, 0.75F),
                PartPose.ZERO);

        // Толстая рифлёная бесшумная подошва и усиленный каблук
        leg.addOrReplaceChild("boot_sole_front",
                CubeListBuilder.create().texOffs(SOLE_U, SOLE_V)
                        .addBox(-2.55F, 11.45F, -3.45F, 5.1F, 0.8F, 6.0F),
                PartPose.ZERO);
        leg.addOrReplaceChild("boot_heel_guard",
                CubeListBuilder.create().texOffs(STEEL_U + 16, STEEL_V + 22)
                        .addBox(-2.25F, 10.25F, 2.25F, 4.5F, 1.55F, 0.52F),
                PartPose.ZERO);
    }

    public void renderChestplateOnly(PoseStack poseStack, VertexConsumer buffer, int light, int overlay) {
        this.body.setPos(0.0F, 0.0F, 0.0F);
        this.body.setRotation(0.0F, 0.0F, 0.0F);
        this.rightArm.setPos(-5.0F, 2.0F, 0.0F);
        this.rightArm.setRotation(0.0F, 0.0F, 0.0F);
        this.leftArm.setPos(5.0F, 2.0F, 0.0F);
        this.leftArm.setRotation(0.0F, 0.0F, 0.0F);

        this.body.render(poseStack, buffer, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        this.rightArm.render(poseStack, buffer, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        this.leftArm.render(poseStack, buffer, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
    }

    public void renderLeggingsOnly(PoseStack poseStack, VertexConsumer buffer, int light, int overlay) {
        this.body.setPos(0.0F, 0.0F, 0.0F);
        this.body.setRotation(0.0F, 0.0F, 0.0F);
        this.rightLeg.setPos(-1.9F, 12.0F, 0.0F);
        this.rightLeg.setRotation(0.0F, 0.0F, 0.0F);
        this.leftLeg.setPos(1.9F, 12.0F, 0.0F);
        this.leftLeg.setRotation(0.0F, 0.0F, 0.0F);

        this.body.render(poseStack, buffer, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        this.rightLeg.render(poseStack, buffer, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        this.leftLeg.render(poseStack, buffer, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
    }

    public void renderBootsOnly(PoseStack poseStack, VertexConsumer buffer, int light, int overlay) {
        this.rightLeg.setPos(-2.2F, 12.0F, 0.0F);
        this.rightLeg.setRotation(0.0F, 0.0F, 0.0F);
        this.leftLeg.setPos(2.2F, 12.0F, 0.0F);
        this.leftLeg.setRotation(0.0F, 0.0F, 0.0F);

        this.rightLeg.render(poseStack, buffer, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        this.leftLeg.render(poseStack, buffer, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
