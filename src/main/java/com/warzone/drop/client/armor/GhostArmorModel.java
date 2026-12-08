package com.warzone.drop.client.armor;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * 3D-модель брони «Гоуст» (v3.5.4, 1024x1024 HD поверх 128x128 UV):
 * - Точная 64x64 HD скульптурная маска-череп с превью (без громоздких кубических нашлёпок поверх лица) +
 *   3D тактические наушники ComTac с дужками и микрофоном.
 * - Увеличены зазоры базовых слоёв (head 0.54F, body 0.36F, arms 0.36F, legs 0.32F, shoes 0.54F),
 *   чтобы второй слой скина игрока (шапка 0.50F и куртка/рукава/штаны 0.25F — включая любые полосы
 *   на спине скина!) НИКОГДА не просвечивал сквозь худи и балаклаву!
 */
public class GhostArmorModel {
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // =====================================================================
        // 1. ГОЛОВА: Классическая матовая чёрная балаклава MW2 (0.54F) с принт-черепом
        //    на нижней части лица + тонкие 3D тактические очки + наушники ComTac!
        // =====================================================================
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, new CubeDeformation(0.54F)),
                PartPose.ZERO);

        // Тонкие 3D тактические солнцезащитные очки плотно по лицу (как в классическом MW2!)
        head.addOrReplaceChild("glasses_lens_r",
                CubeListBuilder.create().texOffs(82, 0).addBox(-1.5F, -1.0F, -0.5F, 3, 2, 1, new CubeDeformation(-0.20F)),
                PartPose.offsetAndRotation(-1.76F, -4.85F, -4.42F, 0.0F, 0.10F, 0.0F));
        head.addOrReplaceChild("glasses_lens_l",
                CubeListBuilder.create().texOffs(82, 0).addBox(-1.5F, -1.0F, -0.5F, 3, 2, 1, new CubeDeformation(-0.20F)),
                PartPose.offsetAndRotation(1.76F, -4.85F, -4.42F, 0.0F, -0.10F, 0.0F));
        head.addOrReplaceChild("glasses_bridge",
                CubeListBuilder.create().texOffs(60, 0).addBox(-1.0F, -0.5F, -0.5F, 2, 1, 1, new CubeDeformation(-0.30F)),
                PartPose.offset(0.0F, -5.08F, -4.52F));

        // 3D тактические наушники ComTac: оголовье + металлические дужки + оливковые чашки + микрофон
        head.addOrReplaceChild("hs_band",
                CubeListBuilder.create().texOffs(102, 0).addBox(-4.5F, -8.98F, -1.0F, 9, 1, 2, new CubeDeformation(-0.08F)),
                PartPose.ZERO);
        head.addOrReplaceChild("hs_rail_l",
                CubeListBuilder.create().texOffs(52, 4).addBox(-0.5F, -2.0F, -0.5F, 1, 4, 1, new CubeDeformation(-0.26F)),
                PartPose.offsetAndRotation(4.84F, -6.55F, 0.0F, 0.0F, 0.0F, -0.10F));
        head.addOrReplaceChild("hs_rail_r",
                CubeListBuilder.create().texOffs(52, 4).addBox(-0.5F, -2.0F, -0.5F, 1, 4, 1, new CubeDeformation(-0.26F)),
                PartPose.offsetAndRotation(-4.84F, -6.55F, 0.0F, 0.0F, 0.0F, 0.10F));
        head.addOrReplaceChild("earcup_l",
                CubeListBuilder.create().texOffs(90, 0).addBox(0.0F, -2.0F, -2.0F, 2, 4, 4, new CubeDeformation(-0.28F)),
                PartPose.offsetAndRotation(4.20F, -3.9F, 0.0F, 0.0F, 0.0F, -0.06F));
        head.addOrReplaceChild("earcup_r",
                CubeListBuilder.create().texOffs(90, 0).addBox(-2.0F, -2.0F, -2.0F, 2, 4, 4, new CubeDeformation(-0.28F)),
                PartPose.offsetAndRotation(-4.20F, -3.9F, 0.0F, 0.0F, 0.0F, 0.06F));
        head.addOrReplaceChild("hs_mic",
                CubeListBuilder.create().texOffs(58, 4).addBox(-1.5F, -0.5F, -0.5F, 3, 1, 1, new CubeDeformation(-0.26F)),
                PartPose.offsetAndRotation(2.85F, -2.15F, -4.65F, 0.08F, -0.55F, 0.0F));

        // =====================================================================
        // 2. ТОРС (НАГРУДНИК): Серая худи (0.36F — полностью перекрывает 0.25F слой скина!)
        // =====================================================================
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, new CubeDeformation(0.36F)),
                PartPose.ZERO);

        body.addOrReplaceChild("hood_back",
                CubeListBuilder.create().texOffs(76, 16).addBox(-4.0F, -0.35F, 2.05F, 8, 3, 2, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 0.0F, 0.14F, 0.0F, 0.0F));
        body.addOrReplaceChild("hood_drape_l",
                CubeListBuilder.create().texOffs(44, 48).addBox(-1.0F, -1.0F, -1.5F, 2, 2, 3, new CubeDeformation(-0.16F)),
                PartPose.offsetAndRotation(3.1F, 0.55F, 1.55F, 0.12F, -0.18F, 0.15F));
        body.addOrReplaceChild("hood_drape_r",
                CubeListBuilder.create().texOffs(44, 48).addBox(-1.0F, -1.0F, -1.5F, 2, 2, 3, new CubeDeformation(-0.16F)),
                PartPose.offsetAndRotation(-3.1F, 0.55F, 1.55F, 0.12F, 0.18F, -0.15F));

        // Песочные лямки спереди и аккуратные X-лямки на спине (чётко поверх 0.36F худи)
        body.addOrReplaceChild("front_strap_l",
                CubeListBuilder.create().texOffs(98, 16).addBox(-0.5F, -4.0F, -0.5F, 1, 8, 1, new CubeDeformation(-0.16F)),
                PartPose.offsetAndRotation(2.55F, 3.3F, -2.42F, 0.0F, 0.0F, 0.08F));
        body.addOrReplaceChild("front_strap_r",
                CubeListBuilder.create().texOffs(98, 16).addBox(-0.5F, -4.0F, -0.5F, 1, 8, 1, new CubeDeformation(-0.16F)),
                PartPose.offsetAndRotation(-2.55F, 3.3F, -2.42F, 0.0F, 0.0F, -0.08F));
        body.addOrReplaceChild("back_xstrap_1",
                CubeListBuilder.create().texOffs(98, 16).addBox(-0.5F, -4.0F, -0.5F, 1, 8, 1, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, 4.8F, 2.46F, 0.0F, 0.0F, 0.56F));
        body.addOrReplaceChild("back_xstrap_2",
                CubeListBuilder.create().texOffs(98, 16).addBox(-0.5F, -4.0F, -0.5F, 1, 8, 1, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, 4.8F, 2.52F, 0.0F, 0.0F, -0.56F));

        body.addOrReplaceChild("rig_plate",
                CubeListBuilder.create().texOffs(104, 16).addBox(-4.0F, 4.8F, -2.96F, 8, 4, 1, new CubeDeformation(0.06F)),
                PartPose.ZERO);
        for (int i = -1; i <= 1; i++) {
            float px = i * 2.38F;
            body.addOrReplaceChild("mag_pouch_" + (i + 1),
                    CubeListBuilder.create().texOffs(104, 32).addBox(-1.0F, -2.0F, -0.5F, 2, 4, 1, new CubeDeformation(0.04F)),
                    PartPose.offset(px, 7.0F, -3.38F));
            body.addOrReplaceChild("mag_top_" + (i + 1),
                    CubeListBuilder.create().texOffs(112, 32).addBox(-1.0F, -1.0F, -0.5F, 2, 2, 1, new CubeDeformation(-0.20F)),
                    PartPose.offsetAndRotation(px, 4.65F, -3.30F, 0.0F, 0.0F, i * 0.04F));
        }
        body.addOrReplaceChild("chest_radio",
                CubeListBuilder.create().texOffs(30, 48).addBox(-1.0F, -1.5F, -0.5F, 2, 3, 1, new CubeDeformation(-0.20F)),
                PartPose.offsetAndRotation(2.4F, 2.8F, -2.68F, 0.0F, 0.0F, -0.10F));

        for (int i = -1; i <= 1; i++) {
            body.addOrReplaceChild("back_pouch_" + (i + 1),
                    CubeListBuilder.create().texOffs(94, 32).addBox(-1.5F, -1.5F, -0.5F, 3, 3, 1, new CubeDeformation(-0.10F)),
                    PartPose.offset(i * 2.68F, 9.2F, 2.72F));
        }
        body.addOrReplaceChild("side_pouch_l",
                CubeListBuilder.create().texOffs(70, 32).addBox(0.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.12F)),
                PartPose.offset(4.15F, 8.8F, 0.0F));
        body.addOrReplaceChild("side_pouch_r",
                CubeListBuilder.create().texOffs(70, 32).addBox(-1.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.12F)),
                PartPose.offset(-4.15F, 8.8F, 0.0F));

        // =====================================================================
        // 3. ПРОРАБОТАННЫЕ РУКИ (0.36F — полностью перекрывает 0.25F рукава скина!)
        // =====================================================================
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create()
                        .texOffs(24, 16).addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.36F))
                        .texOffs(78, 32).addBox(-3.0F, 6.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.46F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rightArm.addOrReplaceChild("r_shoulder_panel",
                CubeListBuilder.create().texOffs(40, 16).addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4, new CubeDeformation(0.48F)),
                PartPose.offsetAndRotation(-1.14F, 0.05F, 0.0F, 0.0F, 0.0F, 0.05F));
        rightArm.addOrReplaceChild("r_elbow_pad",
                CubeListBuilder.create().texOffs(58, 16).addBox(-1.5F, -1.5F, -0.5F, 3, 3, 1, new CubeDeformation(-0.15F)),
                PartPose.offset(-1.0F, 3.6F, 2.45F));

        PartDefinition leftArm = root.addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(24, 16).addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.36F))
                        .texOffs(78, 32).addBox(-1.0F, 6.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.46F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        leftArm.addOrReplaceChild("l_shoulder_panel",
                CubeListBuilder.create().texOffs(40, 16).addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4, new CubeDeformation(0.48F)),
                PartPose.offsetAndRotation(1.14F, 0.05F, 0.0F, 0.0F, 0.0F, -0.05F));
        leftArm.addOrReplaceChild("l_elbow_pad",
                CubeListBuilder.create().texOffs(58, 16).addBox(-1.5F, -1.5F, -0.5F, 3, 3, 1, new CubeDeformation(-0.15F)),
                PartPose.offset(1.0F, 3.6F, 2.45F));
        leftArm.addOrReplaceChild("l_tactical_watch",
                CubeListBuilder.create().texOffs(68, 16).addBox(-1.0F, -1.0F, -0.5F, 2, 2, 1, new CubeDeformation(-0.26F)),
                PartPose.offset(1.0F, 6.65F, -2.55F));

        // =====================================================================
        // 4. ПОЯС (Слот штанов — body)
        // =====================================================================
        PartDefinition waist = root.addOrReplaceChild("waist",
                CubeListBuilder.create().texOffs(0, 48).addBox(-4.0F, 10.1F, -2.0F, 8, 2, 4, new CubeDeformation(0.42F)),
                PartPose.ZERO);
        waist.addOrReplaceChild("belt_buckle",
                CubeListBuilder.create().texOffs(24, 48).addBox(-1.0F, -1.0F, -0.5F, 2, 2, 1, new CubeDeformation(-0.16F)),
                PartPose.offset(0.0F, 11.1F, -2.54F));

        // =====================================================================
        // 5. НОГИ (Слот штанов — 0.32F полностью перекрывает 0.25F слой штанов скина!)
        // =====================================================================
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg",
                CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.32F))
                        .texOffs(78, 32).addBox(-2.0F, 2.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.42F))
                        .texOffs(78, 32).addBox(-2.0F, 4.8F, -2.0F, 4, 1, 4, new CubeDeformation(0.42F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        rightLeg.addOrReplaceChild("r_holster",
                CubeListBuilder.create().texOffs(70, 32).addBox(-1.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(-0.06F)),
                PartPose.offsetAndRotation(-2.25F, 3.2F, 0.0F, 0.08F, 0.0F, 0.05F));
        rightLeg.addOrReplaceChild("r_pistol_grip",
                CubeListBuilder.create().texOffs(36, 48).addBox(-0.5F, -1.0F, -1.0F, 1, 2, 2, new CubeDeformation(-0.16F)),
                PartPose.offsetAndRotation(-2.65F, 1.35F, 0.55F, 0.35F, 0.0F, 0.08F));
        rightLeg.addOrReplaceChild("r_kneepad",
                CubeListBuilder.create().texOffs(60, 32).addBox(-2.0F, -1.5F, -0.5F, 4, 3, 1, new CubeDeformation(-0.20F)),
                PartPose.offsetAndRotation(0.0F, 5.5F, -2.48F, 0.06F, 0.0F, 0.0F));

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg",
                CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.32F))
                        .texOffs(78, 32).addBox(-2.0F, 2.2F, -2.0F, 4, 1, 4, new CubeDeformation(0.42F))
                        .texOffs(78, 32).addBox(-2.0F, 4.6F, -2.0F, 4, 1, 4, new CubeDeformation(0.42F)),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        leftLeg.addOrReplaceChild("l_drop_pouch",
                CubeListBuilder.create().texOffs(70, 32).addBox(0.0F, -2.0F, -1.5F, 1, 4, 3, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(2.22F, 3.1F, 0.0F, 0.0F, 0.0F, -0.05F));

        // =====================================================================
        // 6. ОТДЕЛЬНЫЕ БОТИНКИ (0.54F поверх 0.32F штанов — НОЛЬ Z-файтинга!)
        // =====================================================================
        PartDefinition rightShoe = root.addOrReplaceChild("right_shoe",
                CubeListBuilder.create()
                        .texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.54F))
                        .texOffs(32, 32).addBox(-2.0F, 11.1F, -2.5F, 4, 1, 5, new CubeDeformation(0.48F))
                        .texOffs(50, 32).addBox(-2.0F, 10.3F, -3.15F, 4, 2, 1, new CubeDeformation(0.28F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        rightShoe.addOrReplaceChild("r_boot_cuff",
                CubeListBuilder.create().texOffs(78, 32).addBox(-2.0F, 6.8F, -2.0F, 4, 1, 4, new CubeDeformation(0.60F)),
                PartPose.ZERO);

        PartDefinition leftShoe = root.addOrReplaceChild("left_shoe",
                CubeListBuilder.create()
                        .texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.54F))
                        .texOffs(32, 32).addBox(-2.0F, 11.1F, -2.5F, 4, 1, 5, new CubeDeformation(0.48F))
                        .texOffs(50, 32).addBox(-2.0F, 10.3F, -3.15F, 4, 2, 1, new CubeDeformation(0.28F)),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        leftShoe.addOrReplaceChild("l_boot_cuff",
                CubeListBuilder.create().texOffs(78, 32).addBox(-2.0F, 6.8F, -2.0F, 4, 1, 4, new CubeDeformation(0.60F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }
}
