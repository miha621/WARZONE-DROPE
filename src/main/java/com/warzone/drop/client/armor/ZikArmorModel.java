package com.warzone.drop.client.armor;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Детализированная 3D-модель брони «Зик» (по образу солдата-защитника из Far Cry 3, v3.5.0):
 * - Матовый коричнево-оливковый каска-шлем PASGT с боковыми ушными скосами и козырьком,
 *   тёмные тактические очки, жёлтая бандана на лице и жёлтый шарф-шемаг вокруг шеи.
 * - Чёрный бронежилет MOLLE с 3 подсумками и задним ранцем, жёлтые бронированные наплечники,
 *   тёмно-серые налокотники, жёлтые щитки на предплечьях и жёлто-чёрные тактические перчатки.
 * - Оливковые карго-штаны с набедренным подсумком справа, культовые крупные жёлто-золотые
 *   наколенники в чёрной оправе и высокие чёрные берцы с потёртым серым носком!
 */
public class ZikArmorModel {
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // =====================================================================
        // 1. ГОЛОВА: База (0.54F) + 64x64 HD лицо (очки + жёлтая маска) + 3D шлем PASGT!
        // =====================================================================
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, new CubeDeformation(0.54F))
                        .texOffs(32, 0).addBox(-4.0F, -8.0F, -4.34F, 8, 8, 1, new CubeDeformation(0.38F)),
                PartPose.ZERO);

        // Объёмный купол военного шлема PASGT + козырёк + боковые ушные щитки + задний обод!
        head.addOrReplaceChild("helmet_dome",
                CubeListBuilder.create().texOffs(52, 0).addBox(-4.5F, -9.05F, -4.5F, 9, 4, 9, new CubeDeformation(0.24F)),
                PartPose.ZERO);
        head.addOrReplaceChild("helmet_brim",
                CubeListBuilder.create().texOffs(90, 0).addBox(-4.5F, -0.5F, -1.0F, 9, 1, 2, new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(0.0F, -5.85F, -4.45F, 0.14F, 0.0F, 0.0F));
        head.addOrReplaceChild("helmet_ear_l",
                CubeListBuilder.create().texOffs(90, 4).addBox(0.0F, -2.0F, -3.0F, 2, 4, 6, new CubeDeformation(-0.34F)),
                PartPose.offsetAndRotation(3.98F, -4.75F, 0.35F, 0.0F, 0.0F, -0.14F));
        head.addOrReplaceChild("helmet_ear_r",
                CubeListBuilder.create().texOffs(90, 4).addBox(-2.0F, -2.0F, -3.0F, 2, 4, 6, new CubeDeformation(-0.34F)),
                PartPose.offsetAndRotation(-3.98F, -4.75F, 0.35F, 0.0F, 0.0F, 0.14F));
        head.addOrReplaceChild("helmet_back_rim",
                CubeListBuilder.create().texOffs(108, 4).addBox(-4.0F, -1.0F, -0.5F, 8, 2, 1, new CubeDeformation(0.34F)),
                PartPose.offsetAndRotation(0.0F, -4.45F, 4.48F, -0.16F, 0.0F, 0.0F));

        // =====================================================================
        // 2. ТОРС (НАГРУДНИК): Чёрный бронежилет MOLLE + жёлтый шарф-воротник + подсумки + ранец
        // =====================================================================
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, new CubeDeformation(0.36F))
                        .texOffs(40, 16).addBox(-4.0F, -1.05F, -2.5F, 8, 2, 5, new CubeDeformation(0.18F)),
                PartPose.ZERO);

        body.addOrReplaceChild("front_plate",
                CubeListBuilder.create().texOffs(104, 16).addBox(-3.5F, 1.8F, -2.92F, 7, 7, 1, new CubeDeformation(0.08F)),
                PartPose.ZERO);
        for (int i = -1; i <= 1; i++) {
            body.addOrReplaceChild("mag_pouch_" + (i + 1),
                    CubeListBuilder.create().texOffs(96, 16).addBox(-1.0F, -2.0F, -0.5F, 2, 4, 1, new CubeDeformation(0.06F)),
                    PartPose.offset(i * 2.38F, 7.6F, -3.38F));
        }
        body.addOrReplaceChild("back_pack",
                CubeListBuilder.create().texOffs(100, 32).addBox(-3.0F, 2.0F, 2.15F, 6, 7, 2, new CubeDeformation(0.10F)),
                PartPose.ZERO);
        body.addOrReplaceChild("side_pouch_l",
                CubeListBuilder.create().texOffs(72, 32).addBox(0.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.10F)),
                PartPose.offset(4.15F, 8.2F, 0.0F));
        body.addOrReplaceChild("side_pouch_r",
                CubeListBuilder.create().texOffs(72, 32).addBox(-1.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.10F)),
                PartPose.offset(-4.15F, 8.2F, 0.0F));

        // =====================================================================
        // 3. РУКИ: Жёлтые броненаплечники + тёмные рукава + жёлтые щитки предплечий + перчатки
        // =====================================================================
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create()
                        .texOffs(24, 16).addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.36F))
                        .texOffs(46, 48).addBox(-3.0F, 4.6F, -2.0F, 4, 2, 4, new CubeDeformation(0.46F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rightArm.addOrReplaceChild("r_shoulder_yellow",
                CubeListBuilder.create().texOffs(68, 16).addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4, new CubeDeformation(0.50F)),
                PartPose.offsetAndRotation(-1.25F, -0.10F, 0.0F, 0.0F, 0.0F, 0.12F));
        rightArm.addOrReplaceChild("r_bicep_plate",
                CubeListBuilder.create().texOffs(34, 48).addBox(-1.0F, -2.0F, -2.0F, 1, 4, 4, new CubeDeformation(0.10F)),
                PartPose.offset(-2.85F, 2.8F, 0.0F));
        rightArm.addOrReplaceChild("r_elbow_pad",
                CubeListBuilder.create().texOffs(86, 16).addBox(-1.5F, -1.5F, -0.5F, 3, 3, 1, new CubeDeformation(-0.14F)),
                PartPose.offset(-1.0F, 3.6F, 2.48F));

        PartDefinition leftArm = root.addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(24, 16).addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.36F))
                        .texOffs(46, 48).addBox(-1.0F, 4.6F, -2.0F, 4, 2, 4, new CubeDeformation(0.46F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        leftArm.addOrReplaceChild("l_shoulder_yellow",
                CubeListBuilder.create().texOffs(68, 16).addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4, new CubeDeformation(0.50F)),
                PartPose.offsetAndRotation(1.25F, -0.10F, 0.0F, 0.0F, 0.0F, -0.12F));
        leftArm.addOrReplaceChild("l_bicep_plate",
                CubeListBuilder.create().texOffs(34, 48).addBox(0.0F, -2.0F, -2.0F, 1, 4, 4, new CubeDeformation(0.10F)),
                PartPose.offset(2.85F, 2.8F, 0.0F));
        leftArm.addOrReplaceChild("l_elbow_pad",
                CubeListBuilder.create().texOffs(86, 16).addBox(-1.5F, -1.5F, -0.5F, 3, 3, 1, new CubeDeformation(-0.14F)),
                PartPose.offset(1.0F, 3.6F, 2.48F));

        // =====================================================================
        // 4. ПОЯС (Слот штанов — body)
        // =====================================================================
        PartDefinition waist = root.addOrReplaceChild("waist",
                CubeListBuilder.create().texOffs(0, 48).addBox(-4.0F, 10.1F, -2.0F, 8, 2, 4, new CubeDeformation(0.42F)),
                PartPose.ZERO);
        waist.addOrReplaceChild("belt_buckle",
                CubeListBuilder.create().texOffs(26, 48).addBox(-1.0F, -1.0F, -0.5F, 2, 2, 1, new CubeDeformation(-0.16F)),
                PartPose.offset(0.0F, 11.1F, -2.54F));

        // =====================================================================
        // 5. НОГИ (Слот штанов): Оливковые карго-штаны + подсумок справа + ЗОЛОТЫЕ НАКОЛЕННИКИ!
        // =====================================================================
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg",
                CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.32F))
                        .texOffs(82, 32).addBox(-2.0F, 2.0F, -2.0F, 4, 1, 4, new CubeDeformation(0.42F))
                        .texOffs(82, 32).addBox(-2.0F, 5.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.42F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        rightLeg.addOrReplaceChild("r_thigh_pouch",
                CubeListBuilder.create().texOffs(72, 32).addBox(-1.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(0.02F)),
                PartPose.offset(-2.25F, 2.8F, 0.0F));
        rightLeg.addOrReplaceChild("r_kneepad_gold",
                CubeListBuilder.create().texOffs(60, 32).addBox(-2.0F, -2.0F, -0.5F, 4, 4, 1, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(0.0F, 5.55F, -2.56F, 0.06F, 0.0F, 0.0F));

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg",
                CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.32F))
                        .texOffs(82, 32).addBox(-2.0F, 5.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.42F)),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        leftLeg.addOrReplaceChild("l_kneepad_gold",
                CubeListBuilder.create().texOffs(60, 32).addBox(-2.0F, -2.0F, -0.5F, 4, 4, 1, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(0.0F, 5.55F, -2.56F, 0.06F, 0.0F, 0.0F));

        // =====================================================================
        // 6. ОТДЕЛЬНЫЕ БОТИНКИ (Слот ботинок — высокие чёрные берцы с серым носком!)
        // =====================================================================
        PartDefinition rightShoe = root.addOrReplaceChild("right_shoe",
                CubeListBuilder.create()
                        .texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.54F))
                        .texOffs(32, 32).addBox(-2.0F, 11.1F, -2.5F, 4, 1, 5, new CubeDeformation(0.48F))
                        .texOffs(50, 32).addBox(-2.0F, 10.3F, -3.15F, 4, 2, 1, new CubeDeformation(0.28F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        rightShoe.addOrReplaceChild("r_boot_cuff",
                CubeListBuilder.create().texOffs(82, 32).addBox(-2.0F, 6.8F, -2.0F, 4, 1, 4, new CubeDeformation(0.60F)),
                PartPose.ZERO);

        PartDefinition leftShoe = root.addOrReplaceChild("left_shoe",
                CubeListBuilder.create()
                        .texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.54F))
                        .texOffs(32, 32).addBox(-2.0F, 11.1F, -2.5F, 4, 1, 5, new CubeDeformation(0.48F))
                        .texOffs(50, 32).addBox(-2.0F, 10.3F, -3.15F, 4, 2, 1, new CubeDeformation(0.28F)),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        leftShoe.addOrReplaceChild("l_boot_cuff",
                CubeListBuilder.create().texOffs(82, 32).addBox(-2.0F, 6.8F, -2.0F, 4, 1, 4, new CubeDeformation(0.60F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }
}
