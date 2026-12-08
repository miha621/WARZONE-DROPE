package com.warzone.drop.client.armor;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Финальная детализированная 3D-модель брони «Гоуст» (v3.4.3, 512x512 HD поверх 128x128 UV):
 * - Объёмная рельефная 3D маска-череп (надбровные дуги, скулы, челюсть с зубами, тёмные очки) +
 *   тактические наушники ComTac с металлическими дужками и микрофоном.
 * - Проработанные руки: объёмные плечевые накладки с шевронами TF141 (британский флаг),
 *   тёмные усиленные налокотники, утяжки манжет, тактические часы на левом запястье и
 *   матовые чёрные бронированные перчатки со скелетным принтом по костяшкам!
 * - Отдельные узлы ботинок (left_shoe / right_shoe) без Z-файтинга (архитектура Survival Instinct).
 */
public class GhostArmorModel {
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // =====================================================================
        // 1. ГОЛОВА: Балаклава + рельефный 3D череп + 3D очки + наушники ComTac
        // =====================================================================
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, new CubeDeformation(0.12F))
                        .texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 1, new CubeDeformation(0.22F)),
                PartPose.ZERO);

        // Рельефные 3D-кости черепа: нахмуренные надбровные дуги, скулы и челюсть
        head.addOrReplaceChild("skull_brow_r",
                CubeListBuilder.create().texOffs(52, 0).addBox(-1.5F, -0.5F, -0.5F, 3, 1, 1, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(-1.85F, -6.05F, -4.42F, 0.14F, 0.10F, 0.12F));
        head.addOrReplaceChild("skull_brow_l",
                CubeListBuilder.create().texOffs(52, 0).addBox(-1.5F, -0.5F, -0.5F, 3, 1, 1, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(1.85F, -6.05F, -4.42F, 0.14F, -0.10F, -0.12F));
        head.addOrReplaceChild("skull_cheek_r",
                CubeListBuilder.create().texOffs(60, 0).addBox(-1.0F, -1.0F, -0.5F, 2, 2, 1, new CubeDeformation(-0.24F)),
                PartPose.offsetAndRotation(-2.35F, -3.55F, -4.38F, -0.06F, 0.22F, -0.08F));
        head.addOrReplaceChild("skull_cheek_l",
                CubeListBuilder.create().texOffs(60, 0).addBox(-1.0F, -1.0F, -0.5F, 2, 2, 1, new CubeDeformation(-0.24F)),
                PartPose.offsetAndRotation(2.35F, -3.55F, -4.38F, -0.06F, -0.22F, 0.08F));
        head.addOrReplaceChild("skull_jaw",
                CubeListBuilder.create().texOffs(68, 0).addBox(-2.5F, -1.0F, -0.5F, 5, 2, 1, new CubeDeformation(-0.22F)),
                PartPose.offset(0.0F, -1.65F, -4.38F));

        // 3D тёмные тактические очки в глазницах под надбровными дугами
        head.addOrReplaceChild("lens_r",
                CubeListBuilder.create().texOffs(82, 0).addBox(-1.5F, -1.0F, -0.5F, 3, 2, 1, new CubeDeformation(-0.26F)),
                PartPose.offsetAndRotation(-1.85F, -4.65F, -4.40F, 0.0F, 0.14F, 0.0F));
        head.addOrReplaceChild("lens_l",
                CubeListBuilder.create().texOffs(82, 0).addBox(-1.5F, -1.0F, -0.5F, 3, 2, 1, new CubeDeformation(-0.26F)),
                PartPose.offsetAndRotation(1.85F, -4.65F, -4.40F, 0.0F, -0.14F, 0.0F));

        // 3D тактические наушники ComTac: оголовье + дужки + оливковые чашки + микрофон
        head.addOrReplaceChild("hs_band",
                CubeListBuilder.create().texOffs(102, 0).addBox(-4.5F, -8.55F, -1.0F, 9, 1, 2, new CubeDeformation(-0.14F)),
                PartPose.ZERO);
        head.addOrReplaceChild("hs_rail_l",
                CubeListBuilder.create().texOffs(52, 4).addBox(-0.5F, -2.0F, -0.5F, 1, 4, 1, new CubeDeformation(-0.28F)),
                PartPose.offsetAndRotation(4.42F, -6.4F, 0.0F, 0.0F, 0.0F, -0.10F));
        head.addOrReplaceChild("hs_rail_r",
                CubeListBuilder.create().texOffs(52, 4).addBox(-0.5F, -2.0F, -0.5F, 1, 4, 1, new CubeDeformation(-0.28F)),
                PartPose.offsetAndRotation(-4.42F, -6.4F, 0.0F, 0.0F, 0.0F, 0.10F));
        head.addOrReplaceChild("earcup_l",
                CubeListBuilder.create().texOffs(90, 0).addBox(0.0F, -2.0F, -2.0F, 2, 4, 4, new CubeDeformation(-0.32F)),
                PartPose.offsetAndRotation(3.75F, -3.8F, 0.0F, 0.0F, 0.0F, -0.06F));
        head.addOrReplaceChild("earcup_r",
                CubeListBuilder.create().texOffs(90, 0).addBox(-2.0F, -2.0F, -2.0F, 2, 4, 4, new CubeDeformation(-0.32F)),
                PartPose.offsetAndRotation(-3.75F, -3.8F, 0.0F, 0.0F, 0.0F, 0.06F));
        head.addOrReplaceChild("hs_mic",
                CubeListBuilder.create().texOffs(58, 4).addBox(-1.5F, -0.5F, -0.5F, 3, 1, 1, new CubeDeformation(-0.28F)),
                PartPose.offsetAndRotation(2.55F, -2.25F, -4.25F, 0.08F, -0.55F, 0.0F));

        // =====================================================================
        // 2. ТОРС (НАГРУДНИК): Серая худи + капюшон + песочная разгрузка + 3D X-лямки
        // =====================================================================
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, new CubeDeformation(0.14F)),
                PartPose.ZERO);

        body.addOrReplaceChild("hood_back",
                CubeListBuilder.create().texOffs(76, 16).addBox(-4.0F, -0.35F, 1.85F, 8, 3, 2, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 0.0F, 0.14F, 0.0F, 0.0F));
        body.addOrReplaceChild("hood_drape_l",
                CubeListBuilder.create().texOffs(44, 48).addBox(-1.0F, -1.0F, -1.5F, 2, 2, 3, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(3.0F, 0.55F, 1.35F, 0.12F, -0.18F, 0.15F));
        body.addOrReplaceChild("hood_drape_r",
                CubeListBuilder.create().texOffs(44, 48).addBox(-1.0F, -1.0F, -1.5F, 2, 2, 3, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(-3.0F, 0.55F, 1.35F, 0.12F, 0.18F, -0.15F));

        body.addOrReplaceChild("front_strap_l",
                CubeListBuilder.create().texOffs(98, 16).addBox(-0.5F, -4.0F, -0.5F, 1, 8, 1, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(2.55F, 3.3F, -2.18F, 0.0F, 0.0F, 0.08F));
        body.addOrReplaceChild("front_strap_r",
                CubeListBuilder.create().texOffs(98, 16).addBox(-0.5F, -4.0F, -0.5F, 1, 8, 1, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(-2.55F, 3.3F, -2.18F, 0.0F, 0.0F, -0.08F));
        body.addOrReplaceChild("back_xstrap_1",
                CubeListBuilder.create().texOffs(98, 16).addBox(-0.5F, -4.0F, -0.5F, 1, 8, 1, new CubeDeformation(-0.16F)),
                PartPose.offsetAndRotation(0.0F, 4.8F, 2.22F, 0.0F, 0.0F, 0.56F));
        body.addOrReplaceChild("back_xstrap_2",
                CubeListBuilder.create().texOffs(98, 16).addBox(-0.5F, -4.0F, -0.5F, 1, 8, 1, new CubeDeformation(-0.16F)),
                PartPose.offsetAndRotation(0.0F, 4.8F, 2.28F, 0.0F, 0.0F, -0.56F));

        body.addOrReplaceChild("rig_plate",
                CubeListBuilder.create().texOffs(104, 16).addBox(-4.0F, 4.8F, -2.72F, 8, 4, 1, new CubeDeformation(0.04F)),
                PartPose.ZERO);
        for (int i = -1; i <= 1; i++) {
            float px = i * 2.35F;
            body.addOrReplaceChild("mag_pouch_" + (i + 1),
                    CubeListBuilder.create().texOffs(104, 32).addBox(-1.0F, -2.0F, -0.5F, 2, 4, 1, new CubeDeformation(0.02F)),
                    PartPose.offset(px, 7.0F, -3.12F));
            body.addOrReplaceChild("mag_top_" + (i + 1),
                    CubeListBuilder.create().texOffs(112, 32).addBox(-1.0F, -1.0F, -0.5F, 2, 2, 1, new CubeDeformation(-0.22F)),
                    PartPose.offsetAndRotation(px, 4.65F, -3.05F, 0.0F, 0.0F, i * 0.04F));
        }
        body.addOrReplaceChild("chest_radio",
                CubeListBuilder.create().texOffs(30, 48).addBox(-1.0F, -1.5F, -0.5F, 2, 3, 1, new CubeDeformation(-0.22F)),
                PartPose.offsetAndRotation(2.4F, 2.8F, -2.45F, 0.0F, 0.0F, -0.10F));

        for (int i = -1; i <= 1; i++) {
            body.addOrReplaceChild("back_pouch_" + (i + 1),
                    CubeListBuilder.create().texOffs(94, 32).addBox(-1.5F, -1.5F, -0.5F, 3, 3, 1, new CubeDeformation(-0.12F)),
                    PartPose.offset(i * 2.65F, 9.2F, 2.48F));
        }
        body.addOrReplaceChild("side_pouch_l",
                CubeListBuilder.create().texOffs(70, 32).addBox(0.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.15F)),
                PartPose.offset(3.92F, 8.8F, 0.0F));
        body.addOrReplaceChild("side_pouch_r",
                CubeListBuilder.create().texOffs(70, 32).addBox(-1.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.15F)),
                PartPose.offset(-3.92F, 8.8F, 0.0F));

        // =====================================================================
        // 3. ПРОРАБОТАННЫЕ РУКИ: Плечевые панели с флагом TF141 + налокотники + часы + перчатки!
        // =====================================================================
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create()
                        .texOffs(24, 16).addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.16F))
                        .texOffs(78, 32).addBox(-3.0F, 6.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.28F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rightArm.addOrReplaceChild("r_shoulder_panel",
                CubeListBuilder.create().texOffs(40, 16).addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4, new CubeDeformation(0.32F)),
                PartPose.offsetAndRotation(-1.12F, 0.05F, 0.0F, 0.0F, 0.0F, 0.06F));
        rightArm.addOrReplaceChild("r_elbow_pad",
                CubeListBuilder.create().texOffs(58, 16).addBox(-1.5F, -1.5F, -0.5F, 3, 3, 1, new CubeDeformation(-0.18F)),
                PartPose.offset(-1.0F, 3.6F, 2.25F));

        PartDefinition leftArm = root.addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(24, 16).addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.16F))
                        .texOffs(78, 32).addBox(-1.0F, 6.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.28F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        leftArm.addOrReplaceChild("l_shoulder_panel",
                CubeListBuilder.create().texOffs(40, 16).addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4, new CubeDeformation(0.32F)),
                PartPose.offsetAndRotation(1.12F, 0.05F, 0.0F, 0.0F, 0.0F, -0.06F));
        leftArm.addOrReplaceChild("l_elbow_pad",
                CubeListBuilder.create().texOffs(58, 16).addBox(-1.5F, -1.5F, -0.5F, 3, 3, 1, new CubeDeformation(-0.18F)),
                PartPose.offset(1.0F, 3.6F, 2.25F));
        // Тактические часы на левом запястье!
        leftArm.addOrReplaceChild("l_tactical_watch",
                CubeListBuilder.create().texOffs(68, 16).addBox(-1.0F, -1.0F, -0.5F, 2, 2, 1, new CubeDeformation(-0.28F)),
                PartPose.offset(1.0F, 6.65F, -2.35F));

        // =====================================================================
        // 4. ПОЯС (Слот штанов — body)
        // =====================================================================
        PartDefinition waist = root.addOrReplaceChild("waist",
                CubeListBuilder.create().texOffs(0, 48).addBox(-4.0F, 10.1F, -2.0F, 8, 2, 4, new CubeDeformation(0.26F)),
                PartPose.ZERO);
        waist.addOrReplaceChild("belt_buckle",
                CubeListBuilder.create().texOffs(24, 48).addBox(-1.0F, -1.0F, -0.5F, 2, 2, 1, new CubeDeformation(-0.18F)),
                PartPose.offset(0.0F, 11.1F, -2.35F));

        // =====================================================================
        // 5. НОГИ (Слот штанов): Мультикам-штаны + ремни + кобура + правый наколенник + подсумок
        // =====================================================================
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg",
                CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.12F))
                        .texOffs(78, 32).addBox(-2.0F, 2.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.26F))
                        .texOffs(78, 32).addBox(-2.0F, 4.8F, -2.0F, 4, 1, 4, new CubeDeformation(0.26F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        rightLeg.addOrReplaceChild("r_holster",
                CubeListBuilder.create().texOffs(70, 32).addBox(-1.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(-2.05F, 3.2F, 0.0F, 0.08F, 0.0F, 0.05F));
        rightLeg.addOrReplaceChild("r_pistol_grip",
                CubeListBuilder.create().texOffs(36, 48).addBox(-0.5F, -1.0F, -1.0F, 1, 2, 2, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(-2.45F, 1.35F, 0.55F, 0.35F, 0.0F, 0.08F));
        rightLeg.addOrReplaceChild("r_kneepad",
                CubeListBuilder.create().texOffs(60, 32).addBox(-2.0F, -1.5F, -0.5F, 4, 3, 1, new CubeDeformation(-0.22F)),
                PartPose.offsetAndRotation(0.0F, 5.5F, -2.28F, 0.06F, 0.0F, 0.0F));

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg",
                CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.12F))
                        .texOffs(78, 32).addBox(-2.0F, 2.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.26F))
                        .texOffs(78, 32).addBox(-2.0F, 4.6F, -2.0F, 4, 1, 4, new CubeDeformation(0.26F)),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        leftLeg.addOrReplaceChild("l_drop_pouch",
                CubeListBuilder.create().texOffs(70, 32).addBox(0.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(2.02F, 3.1F, 0.0F, 0.0F, 0.0F, -0.05F));

        // =====================================================================
        // 6. ОТДЕЛЬНЫЕ БОТИНКИ (Слот ботинок — поверх штанов, НОЛЬ Z-файтинга!)
        // =====================================================================
        PartDefinition rightShoe = root.addOrReplaceChild("right_shoe",
                CubeListBuilder.create()
                        .texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.40F))
                        .texOffs(32, 32).addBox(-2.0F, 11.1F, -2.5F, 4, 1, 5, new CubeDeformation(0.36F))
                        .texOffs(50, 32).addBox(-2.0F, 10.3F, -3.05F, 4, 2, 1, new CubeDeformation(0.22F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        rightShoe.addOrReplaceChild("r_boot_cuff",
                CubeListBuilder.create().texOffs(78, 32).addBox(-2.0F, 6.8F, -2.0F, 4, 1, 4, new CubeDeformation(0.48F)),
                PartPose.ZERO);

        PartDefinition leftShoe = root.addOrReplaceChild("left_shoe",
                CubeListBuilder.create()
                        .texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.40F))
                        .texOffs(32, 32).addBox(-2.0F, 11.1F, -2.5F, 4, 1, 5, new CubeDeformation(0.36F))
                        .texOffs(50, 32).addBox(-2.0F, 10.3F, -3.05F, 4, 2, 1, new CubeDeformation(0.22F)),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        leftShoe.addOrReplaceChild("l_boot_cuff",
                CubeListBuilder.create().texOffs(78, 32).addBox(-2.0F, 6.8F, -2.0F, 4, 1, 4, new CubeDeformation(0.48F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }
}
