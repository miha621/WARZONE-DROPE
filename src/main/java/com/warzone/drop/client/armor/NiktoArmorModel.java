package com.warzone.drop.client.armor;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Финальная детализированная 3D-модель брони «Никто» (v3.4.3, 512x512 HD поверх 128x128 UV):
 * - Полностью проработанная многослойная баллистическая маска (лобный козырёк, носовой гребень,
 *   угловые скуловые бронещитки с заклёпками, респираторный подбородок с прорезями,
 *   без наезжающих чёрных полос на лоб!).
 * - Увеличенные объёмные многоярусные наплечники (3-сегментная бронезащита плеч).
 * - Тяжёлый жилет MP-0, граната, 3D X-ремни, нож, кукри, паховый щиток, наколенники и берцы!
 */
public class NiktoArmorModel {
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // =====================================================================
        // 1. ГОЛОВА: Обмотанный чёрный капюшон + ПОЛНАЯ многослойная баллистическая маска!
        // =====================================================================
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, new CubeDeformation(0.14F))
                        .texOffs(32, 0).addBox(-4.0F, -8.0F, -4.15F, 8, 8, 1, new CubeDeformation(0.24F)),
                PartPose.ZERO);

        // Многослойная скульптура баллистической маски «Никто»:
        // Нависающий налобный щиток, центральный носовой гребень, угловые скулы и респираторный подбородок!
        head.addOrReplaceChild("mask_brow",
                CubeListBuilder.create().texOffs(52, 0).addBox(-4.0F, -1.0F, -0.5F, 8, 2, 1, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(0.0F, -6.75F, -4.62F, 0.14F, 0.0F, 0.0F));
        head.addOrReplaceChild("mask_nose_bridge",
                CubeListBuilder.create().texOffs(70, 0).addBox(-1.0F, -2.0F, -0.5F, 2, 4, 1, new CubeDeformation(-0.22F)),
                PartPose.offsetAndRotation(0.0F, -4.35F, -4.72F, -0.08F, 0.0F, 0.0F));
        head.addOrReplaceChild("mask_chin_guard",
                CubeListBuilder.create().texOffs(88, 0).addBox(-2.0F, -1.5F, -0.5F, 4, 3, 1, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(0.0F, -1.55F, -4.62F, 0.12F, 0.0F, 0.0F));
        head.addOrReplaceChild("cheek_l",
                CubeListBuilder.create().texOffs(78, 0).addBox(0.0F, -2.5F, -1.0F, 2, 5, 2, new CubeDeformation(-0.34F)),
                PartPose.offsetAndRotation(3.05F, -3.2F, -3.55F, 0.0F, 0.34F, 0.0F));
        head.addOrReplaceChild("cheek_r",
                CubeListBuilder.create().texOffs(78, 0).addBox(-2.0F, -2.5F, -1.0F, 2, 5, 2, new CubeDeformation(-0.34F)),
                PartPose.offsetAndRotation(-3.05F, -3.2F, -3.55F, 0.0F, -0.34F, 0.0F));
        head.addOrReplaceChild("ear_guard_l",
                CubeListBuilder.create().texOffs(100, 0).addBox(0.0F, -2.0F, -2.0F, 1, 4, 4, new CubeDeformation(-0.10F)),
                PartPose.offset(3.92F, -4.0F, 0.0F));
        head.addOrReplaceChild("ear_guard_r",
                CubeListBuilder.create().texOffs(100, 0).addBox(-1.0F, -2.0F, -2.0F, 1, 4, 4, new CubeDeformation(-0.10F)),
                PartPose.offset(-3.92F, -4.0F, 0.0F));

        // =====================================================================
        // 2. ТОРС (НАГРУДНИК): Тяжёлый жилет MP-0 + бронеплиты + 3 магазина + граната + кукри
        // =====================================================================
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, new CubeDeformation(0.16F))
                        .texOffs(70, 16).addBox(-4.0F, -1.1F, -2.5F, 8, 2, 5, new CubeDeformation(0.08F)),
                PartPose.ZERO);

        body.addOrReplaceChild("front_plate",
                CubeListBuilder.create().texOffs(94, 32).addBox(-3.5F, 1.8F, -2.68F, 7, 7, 1, new CubeDeformation(0.06F)),
                PartPose.ZERO);
        body.addOrReplaceChild("back_plate",
                CubeListBuilder.create().texOffs(94, 32).addBox(-3.5F, 1.6F, 1.68F, 7, 7, 1, new CubeDeformation(0.06F)),
                PartPose.ZERO);

        for (int i = -1; i <= 1; i++) {
            body.addOrReplaceChild("mag_pouch_" + (i + 1),
                    CubeListBuilder.create().texOffs(104, 16).addBox(-1.0F, -2.0F, -0.5F, 2, 4, 1, new CubeDeformation(0.04F)),
                    PartPose.offset(i * 2.35F, 7.6F, -3.12F));
        }
        body.addOrReplaceChild("frag_grenade",
                CubeListBuilder.create().texOffs(112, 16).addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, new CubeDeformation(-0.22F)),
                PartPose.offsetAndRotation(-2.25F, 4.75F, -3.22F, 0.0F, 0.0F, 0.14F));

        body.addOrReplaceChild("back_xstrap_1",
                CubeListBuilder.create().texOffs(98, 16).addBox(-0.5F, -4.5F, -0.5F, 1, 9, 1, new CubeDeformation(-0.16F)),
                PartPose.offsetAndRotation(0.0F, 5.2F, 2.42F, 0.0F, 0.0F, 0.58F));
        body.addOrReplaceChild("back_xstrap_2",
                CubeListBuilder.create().texOffs(98, 16).addBox(-0.5F, -4.5F, -0.5F, 1, 9, 1, new CubeDeformation(-0.16F)),
                PartPose.offsetAndRotation(0.0F, 5.2F, 2.48F, 0.0F, 0.0F, -0.58F));
        body.addOrReplaceChild("back_knife",
                CubeListBuilder.create().texOffs(28, 48).addBox(-0.5F, -2.5F, -0.5F, 1, 5, 1, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(2.35F, 3.0F, 2.68F, 0.0F, 0.0F, 0.45F));
        body.addOrReplaceChild("kukri_sheath",
                CubeListBuilder.create().texOffs(0, 48).addBox(-3.5F, -1.0F, -0.5F, 7, 2, 1, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(-0.6F, 9.8F, 2.58F, 0.0F, 0.0F, -0.08F));
        body.addOrReplaceChild("kukri_grip",
                CubeListBuilder.create().texOffs(18, 48).addBox(-1.5F, -0.5F, -0.5F, 3, 1, 1, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(3.7F, 9.3F, 2.55F, 0.0F, 0.0F, -0.24F));

        body.addOrReplaceChild("side_pouch_l",
                CubeListBuilder.create().texOffs(70, 32).addBox(0.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.10F)),
                PartPose.offset(3.92F, 8.2F, 0.0F));
        body.addOrReplaceChild("side_pouch_r",
                CubeListBuilder.create().texOffs(70, 32).addBox(-1.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.10F)),
                PartPose.offset(-3.92F, 8.2F, 0.0F));

        // =====================================================================
        // 3. РУКИ + УВЕЛИЧЕННЫЕ ОБЪЁМНЫЕ 3-СЕГМЕНТНЫЕ БРОНЕНАПЛЕЧНИКИ НИКТО!
        // =====================================================================
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create()
                        .texOffs(24, 16).addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.16F))
                        .texOffs(78, 32).addBox(-3.0F, 3.0F, -2.0F, 4, 1, 4, new CubeDeformation(0.28F))
                        .texOffs(78, 32).addBox(-3.0F, 6.4F, -2.0F, 4, 1, 4, new CubeDeformation(0.28F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        // Объёмный верхний броненаплечник + угловая внешняя пластина!
        rightArm.addOrReplaceChild("r_pauldron_main",
                CubeListBuilder.create().texOffs(40, 16).addBox(-2.0F, -2.0F, -2.5F, 4, 4, 5, new CubeDeformation(0.45F)),
                PartPose.offsetAndRotation(-1.35F, -0.15F, 0.0F, 0.0F, 0.0F, 0.14F));
        rightArm.addOrReplaceChild("r_pauldron_outer",
                CubeListBuilder.create().texOffs(60, 16).addBox(-1.0F, -2.0F, -2.0F, 1, 4, 4, new CubeDeformation(0.18F)),
                PartPose.offsetAndRotation(-3.55F, 0.85F, 0.0F, 0.0F, 0.0F, 0.22F));

        PartDefinition leftArm = root.addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(24, 16).addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.16F))
                        .texOffs(78, 32).addBox(-1.0F, 3.0F, -2.0F, 4, 1, 4, new CubeDeformation(0.28F))
                        .texOffs(78, 32).addBox(-1.0F, 6.4F, -2.0F, 4, 1, 4, new CubeDeformation(0.28F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        leftArm.addOrReplaceChild("l_pauldron_main",
                CubeListBuilder.create().texOffs(40, 16).addBox(-2.0F, -2.0F, -2.5F, 4, 4, 5, new CubeDeformation(0.45F)),
                PartPose.offsetAndRotation(1.35F, -0.15F, 0.0F, 0.0F, 0.0F, -0.14F));
        leftArm.addOrReplaceChild("l_pauldron_outer",
                CubeListBuilder.create().texOffs(60, 16).addBox(0.0F, -2.0F, -2.0F, 1, 4, 4, new CubeDeformation(0.18F)),
                PartPose.offsetAndRotation(3.55F, 0.85F, 0.0F, 0.0F, 0.0F, -0.22F));

        // =====================================================================
        // 4. ПОЯС И ПАХОВЫЙ БРОНЕЩИТОК (Слот штанов — body)
        // =====================================================================
        PartDefinition waist = root.addOrReplaceChild("waist",
                CubeListBuilder.create().texOffs(34, 48).addBox(-4.0F, 10.0F, -2.0F, 8, 2, 4, new CubeDeformation(0.28F)),
                PartPose.ZERO);
        waist.addOrReplaceChild("belt_buckle",
                CubeListBuilder.create().texOffs(60, 48).addBox(-1.0F, -1.0F, -0.5F, 2, 2, 1, new CubeDeformation(-0.20F)),
                PartPose.offset(0.0F, 11.0F, -2.38F));
        waist.addOrReplaceChild("groin_flap",
                CubeListBuilder.create().texOffs(60, 32).addBox(-2.0F, 0.0F, -0.5F, 4, 3, 1, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0.0F, 11.1F, -2.35F, -0.08F, 0.0F, 0.0F));

        // =====================================================================
        // 5. НОГИ (Слот штанов): Оливковые штаны + ремни + кобуры + наколенники
        // =====================================================================
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg",
                CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.12F))
                        .texOffs(78, 32).addBox(-2.0F, 2.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.28F))
                        .texOffs(78, 32).addBox(-2.0F, 4.8F, -2.0F, 4, 1, 4, new CubeDeformation(0.28F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        rightLeg.addOrReplaceChild("r_holster",
                CubeListBuilder.create().texOffs(70, 32).addBox(-1.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.08F)),
                PartPose.offset(-2.05F, 3.2F, 0.0F));
        rightLeg.addOrReplaceChild("r_kneepad",
                CubeListBuilder.create().texOffs(60, 32).addBox(-2.0F, -1.5F, -0.5F, 4, 3, 1, new CubeDeformation(-0.24F)),
                PartPose.offsetAndRotation(0.0F, 5.5F, -2.28F, 0.06F, 0.0F, 0.0F));

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg",
                CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.12F))
                        .texOffs(78, 32).addBox(-2.0F, 2.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.28F))
                        .texOffs(78, 32).addBox(-2.0F, 4.8F, -2.0F, 4, 1, 4, new CubeDeformation(0.28F)),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        leftLeg.addOrReplaceChild("l_holster",
                CubeListBuilder.create().texOffs(70, 32).addBox(0.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.08F)),
                PartPose.offset(2.05F, 3.2F, 0.0F));
        leftLeg.addOrReplaceChild("l_kneepad",
                CubeListBuilder.create().texOffs(60, 32).addBox(-2.0F, -1.5F, -0.5F, 4, 3, 1, new CubeDeformation(-0.24F)),
                PartPose.offsetAndRotation(0.0F, 5.5F, -2.28F, 0.06F, 0.0F, 0.0F));

        // =====================================================================
        // 6. ОТДЕЛЬНЫЕ БЕРЦЫ (Слот ботинок — поверх штанов, НОЛЬ Z-файтинга!)
        // =====================================================================
        PartDefinition rightShoe = root.addOrReplaceChild("right_shoe",
                CubeListBuilder.create()
                        .texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.40F))
                        .texOffs(32, 32).addBox(-2.0F, 11.1F, -2.5F, 4, 1, 5, new CubeDeformation(0.36F))
                        .texOffs(50, 32).addBox(-2.0F, 10.3F, -3.05F, 4, 2, 1, new CubeDeformation(0.22F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        rightShoe.addOrReplaceChild("r_boot_strap",
                CubeListBuilder.create().texOffs(78, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 1, 4, new CubeDeformation(0.48F)),
                PartPose.ZERO);

        PartDefinition leftShoe = root.addOrReplaceChild("left_shoe",
                CubeListBuilder.create()
                        .texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.40F))
                        .texOffs(32, 32).addBox(-2.0F, 11.1F, -2.5F, 4, 1, 5, new CubeDeformation(0.36F))
                        .texOffs(50, 32).addBox(-2.0F, 10.3F, -3.05F, 4, 2, 1, new CubeDeformation(0.22F)),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        leftShoe.addOrReplaceChild("l_boot_strap",
                CubeListBuilder.create().texOffs(78, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 1, 4, new CubeDeformation(0.48F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }
}
