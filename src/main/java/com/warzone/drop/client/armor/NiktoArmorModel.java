package com.warzone.drop.client.armor;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * 3D-модель брони «Никто» (v3.4.4, 1024x1024 HD поверх 128x128 UV):
 * - Точная 64x64 HD баллистическая маска с превью (убраны громоздкие Т-образные блоки поверх лица),
 *   аккуратные боковые скосы скул и защита ушей.
 * - Увеличенные объёмные многоярусные наплечники + анти-просвет слоёв скина игрока (0.36F / 0.54F)!
 */
public class NiktoArmorModel {
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // =====================================================================
        // 1. ГОЛОВА: Обмотанный чёрный капюшон (0.54F) + чистая 64x64 HD маска «Никто»!
        // =====================================================================
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, new CubeDeformation(0.54F))
                        .texOffs(32, 0).addBox(-4.0F, -8.0F, -4.35F, 8, 8, 1, new CubeDeformation(0.40F)),
                PartPose.ZERO);

        // Аккуратные боковые скосы скул и ушная защита (не перекрывают лицо маски!)
        head.addOrReplaceChild("cheek_l",
                CubeListBuilder.create().texOffs(78, 0).addBox(0.0F, -2.5F, -1.0F, 2, 5, 2, new CubeDeformation(-0.34F)),
                PartPose.offsetAndRotation(3.75F, -3.3F, -3.45F, 0.0F, 0.30F, 0.0F));
        head.addOrReplaceChild("cheek_r",
                CubeListBuilder.create().texOffs(78, 0).addBox(-2.0F, -2.5F, -1.0F, 2, 5, 2, new CubeDeformation(-0.34F)),
                PartPose.offsetAndRotation(-3.75F, -3.3F, -3.45F, 0.0F, -0.30F, 0.0F));
        head.addOrReplaceChild("ear_guard_l",
                CubeListBuilder.create().texOffs(100, 0).addBox(0.0F, -2.0F, -2.0F, 1, 4, 4, new CubeDeformation(-0.08F)),
                PartPose.offset(4.32F, -4.0F, 0.0F));
        head.addOrReplaceChild("ear_guard_r",
                CubeListBuilder.create().texOffs(100, 0).addBox(-1.0F, -2.0F, -2.0F, 1, 4, 4, new CubeDeformation(-0.08F)),
                PartPose.offset(-4.32F, -4.0F, 0.0F));

        // =====================================================================
        // 2. ТОРС (НАГРУДНИК): Тяжёлый жилет MP-0 (0.36F) + бронеплиты + граната + кукри
        // =====================================================================
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, new CubeDeformation(0.36F))
                        .texOffs(70, 16).addBox(-4.0F, -1.1F, -2.5F, 8, 2, 5, new CubeDeformation(0.18F)),
                PartPose.ZERO);

        body.addOrReplaceChild("front_plate",
                CubeListBuilder.create().texOffs(94, 32).addBox(-3.5F, 1.8F, -2.92F, 7, 7, 1, new CubeDeformation(0.08F)),
                PartPose.ZERO);
        body.addOrReplaceChild("back_plate",
                CubeListBuilder.create().texOffs(94, 32).addBox(-3.5F, 1.6F, 1.92F, 7, 7, 1, new CubeDeformation(0.08F)),
                PartPose.ZERO);

        for (int i = -1; i <= 1; i++) {
            body.addOrReplaceChild("mag_pouch_" + (i + 1),
                    CubeListBuilder.create().texOffs(104, 16).addBox(-1.0F, -2.0F, -0.5F, 2, 4, 1, new CubeDeformation(0.06F)),
                    PartPose.offset(i * 2.38F, 7.6F, -3.38F));
        }
        body.addOrReplaceChild("frag_grenade",
                CubeListBuilder.create().texOffs(112, 16).addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, new CubeDeformation(-0.20F)),
                PartPose.offsetAndRotation(-2.25F, 4.75F, -3.48F, 0.0F, 0.0F, 0.14F));

        body.addOrReplaceChild("back_xstrap_1",
                CubeListBuilder.create().texOffs(98, 16).addBox(-0.5F, -4.5F, -0.5F, 1, 9, 1, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, 5.2F, 2.66F, 0.0F, 0.0F, 0.58F));
        body.addOrReplaceChild("back_xstrap_2",
                CubeListBuilder.create().texOffs(98, 16).addBox(-0.5F, -4.5F, -0.5F, 1, 9, 1, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, 5.2F, 2.72F, 0.0F, 0.0F, -0.58F));
        body.addOrReplaceChild("back_knife",
                CubeListBuilder.create().texOffs(28, 48).addBox(-0.5F, -2.5F, -0.5F, 1, 5, 1, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(2.35F, 3.0F, 2.92F, 0.0F, 0.0F, 0.45F));
        body.addOrReplaceChild("kukri_sheath",
                CubeListBuilder.create().texOffs(0, 48).addBox(-3.5F, -1.0F, -0.5F, 7, 2, 1, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(-0.6F, 9.8F, 2.82F, 0.0F, 0.0F, -0.08F));
        body.addOrReplaceChild("kukri_grip",
                CubeListBuilder.create().texOffs(18, 48).addBox(-1.5F, -0.5F, -0.5F, 3, 1, 1, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(3.7F, 9.3F, 2.78F, 0.0F, 0.0F, -0.24F));

        body.addOrReplaceChild("side_pouch_l",
                CubeListBuilder.create().texOffs(70, 32).addBox(0.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.08F)),
                PartPose.offset(4.15F, 8.2F, 0.0F));
        body.addOrReplaceChild("side_pouch_r",
                CubeListBuilder.create().texOffs(70, 32).addBox(-1.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.08F)),
                PartPose.offset(-4.15F, 8.2F, 0.0F));

        // =====================================================================
        // 3. РУКИ (0.36F) + УВЕЛИЧЕННЫЕ ОБЪЁМНЫЕ 3-СЕГМЕНТНЫЕ БРОНЕНАПЛЕЧНИКИ!
        // =====================================================================
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create()
                        .texOffs(24, 16).addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.36F))
                        .texOffs(78, 32).addBox(-3.0F, 3.0F, -2.0F, 4, 1, 4, new CubeDeformation(0.46F))
                        .texOffs(78, 32).addBox(-3.0F, 6.4F, -2.0F, 4, 1, 4, new CubeDeformation(0.46F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rightArm.addOrReplaceChild("r_pauldron_main",
                CubeListBuilder.create().texOffs(40, 16).addBox(-2.0F, -2.0F, -2.5F, 4, 4, 5, new CubeDeformation(0.56F)),
                PartPose.offsetAndRotation(-1.42F, -0.15F, 0.0F, 0.0F, 0.0F, 0.14F));
        rightArm.addOrReplaceChild("r_pauldron_outer",
                CubeListBuilder.create().texOffs(60, 16).addBox(-1.0F, -2.0F, -2.0F, 1, 4, 4, new CubeDeformation(0.24F)),
                PartPose.offsetAndRotation(-3.68F, 0.85F, 0.0F, 0.0F, 0.0F, 0.22F));

        PartDefinition leftArm = root.addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(24, 16).addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.36F))
                        .texOffs(78, 32).addBox(-1.0F, 3.0F, -2.0F, 4, 1, 4, new CubeDeformation(0.46F))
                        .texOffs(78, 32).addBox(-1.0F, 6.4F, -2.0F, 4, 1, 4, new CubeDeformation(0.46F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        leftArm.addOrReplaceChild("l_pauldron_main",
                CubeListBuilder.create().texOffs(40, 16).addBox(-2.0F, -2.0F, -2.5F, 4, 4, 5, new CubeDeformation(0.56F)),
                PartPose.offsetAndRotation(1.42F, -0.15F, 0.0F, 0.0F, 0.0F, -0.14F));
        leftArm.addOrReplaceChild("l_pauldron_outer",
                CubeListBuilder.create().texOffs(60, 16).addBox(0.0F, -2.0F, -2.0F, 1, 4, 4, new CubeDeformation(0.24F)),
                PartPose.offsetAndRotation(3.68F, 0.85F, 0.0F, 0.0F, 0.0F, -0.22F));

        // =====================================================================
        // 4. ПОЯС И ПАХОВЫЙ БРОНЕЩИТОК (Слот штанов — body)
        // =====================================================================
        PartDefinition waist = root.addOrReplaceChild("waist",
                CubeListBuilder.create().texOffs(34, 48).addBox(-4.0F, 10.0F, -2.0F, 8, 2, 4, new CubeDeformation(0.44F)),
                PartPose.ZERO);
        waist.addOrReplaceChild("belt_buckle",
                CubeListBuilder.create().texOffs(60, 48).addBox(-1.0F, -1.0F, -0.5F, 2, 2, 1, new CubeDeformation(-0.18F)),
                PartPose.offset(0.0F, 11.0F, -2.56F));
        waist.addOrReplaceChild("groin_flap",
                CubeListBuilder.create().texOffs(60, 32).addBox(-2.0F, 0.0F, -0.5F, 4, 3, 1, new CubeDeformation(0.08F)),
                PartPose.offsetAndRotation(0.0F, 11.1F, -2.56F, -0.08F, 0.0F, 0.0F));

        // =====================================================================
        // 5. НОГИ (Слот штанов — 0.32F) + БЕРЦЫ (0.54F)
        // =====================================================================
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg",
                CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.32F))
                        .texOffs(78, 32).addBox(-2.0F, 2.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.42F))
                        .texOffs(78, 32).addBox(-2.0F, 4.8F, -2.0F, 4, 1, 4, new CubeDeformation(0.42F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        rightLeg.addOrReplaceChild("r_holster",
                CubeListBuilder.create().texOffs(70, 32).addBox(-1.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.06F)),
                PartPose.offset(-2.25F, 3.2F, 0.0F));
        rightLeg.addOrReplaceChild("r_kneepad",
                CubeListBuilder.create().texOffs(60, 32).addBox(-2.0F, -1.5F, -0.5F, 4, 3, 1, new CubeDeformation(-0.20F)),
                PartPose.offsetAndRotation(0.0F, 5.5F, -2.48F, 0.06F, 0.0F, 0.0F));

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg",
                CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.32F))
                        .texOffs(78, 32).addBox(-2.0F, 2.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.42F))
                        .texOffs(78, 32).addBox(-2.0F, 4.8F, -2.0F, 4, 1, 4, new CubeDeformation(0.42F)),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        leftLeg.addOrReplaceChild("l_holster",
                CubeListBuilder.create().texOffs(70, 32).addBox(0.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.06F)),
                PartPose.offset(2.25F, 3.2F, 0.0F));
        leftLeg.addOrReplaceChild("l_kneepad",
                CubeListBuilder.create().texOffs(60, 32).addBox(-2.0F, -1.5F, -0.5F, 4, 3, 1, new CubeDeformation(-0.20F)),
                PartPose.offsetAndRotation(0.0F, 5.5F, -2.48F, 0.06F, 0.0F, 0.0F));

        PartDefinition rightShoe = root.addOrReplaceChild("right_shoe",
                CubeListBuilder.create()
                        .texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.54F))
                        .texOffs(32, 32).addBox(-2.0F, 11.1F, -2.5F, 4, 1, 5, new CubeDeformation(0.48F))
                        .texOffs(50, 32).addBox(-2.0F, 10.3F, -3.15F, 4, 2, 1, new CubeDeformation(0.28F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        rightShoe.addOrReplaceChild("r_boot_strap",
                CubeListBuilder.create().texOffs(78, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 1, 4, new CubeDeformation(0.60F)),
                PartPose.ZERO);

        PartDefinition leftShoe = root.addOrReplaceChild("left_shoe",
                CubeListBuilder.create()
                        .texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.54F))
                        .texOffs(32, 32).addBox(-2.0F, 11.1F, -2.5F, 4, 1, 5, new CubeDeformation(0.48F))
                        .texOffs(50, 32).addBox(-2.0F, 10.3F, -3.15F, 4, 2, 1, new CubeDeformation(0.28F)),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        leftShoe.addOrReplaceChild("l_boot_strap",
                CubeListBuilder.create().texOffs(78, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 1, 4, new CubeDeformation(0.60F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }
}
