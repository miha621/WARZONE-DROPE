package com.corvo.abilities.client.mask;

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
 * 3D-маска Корво Аттано с аккуратным подтянутым капюшоном ассасина:
 * - Умеренный, анатомичный объём капюшона (без громоздкости), лёгкий козырёк и аккуратные складки сзади.
 * - Суженный хищный рот и челюсть маски.
 * - Телескопическая латунная линза на правом глазу, серебряные швы и латунные заклёпки.
 */
public class CorvoMaskModel extends HumanoidModel<LivingEntity> {

    public CorvoMaskModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);

        // =====================================================================
        // 1. АККУРАТНЫЙ ПОДТЯНУТЫЙ КАПЮШОН АССАСИНА (Зона 2: u=64..127, v=0..47)
        // =====================================================================
        // Плотный базовый каркас капюшона вокруг головы
        head.addOrReplaceChild("cowl_inner_back",
                CubeListBuilder.create().texOffs(64, 0).addBox(-4.5F, -8.6F, 0.8F, 9.0F, 9.0F, 3.7F),
                PartPose.ZERO);
        head.addOrReplaceChild("cowl_inner_top",
                CubeListBuilder.create().texOffs(64, 14).addBox(-4.5F, -8.75F, -4.5F, 9.0F, 2.0F, 6.0F),
                PartPose.ZERO);

        // Умеренный верхний купол капюшона (подтянутый силуэт вместо громоздкого)
        head.addOrReplaceChild("hood_crown_outer",
                CubeListBuilder.create().texOffs(64, 0).addBox(-4.85F, -9.20F, -4.85F, 9.7F, 1.55F, 9.55F),
                PartPose.rotation(-0.04F, 0.0F, 0.0F));
        head.addOrReplaceChild("hood_crown_fold_ridge",
                CubeListBuilder.create().texOffs(64, 14).addBox(-4.15F, -9.48F, -2.6F, 8.3F, 0.72F, 6.8F),
                PartPose.rotation(-0.08F, 0.0F, 0.0F));

        // Аккуратный нависший козырёк капюшона над маской
        head.addOrReplaceChild("hood_front_visor",
                CubeListBuilder.create().texOffs(64, 16).addBox(-4.80F, -9.00F, -5.60F, 9.6F, 1.25F, 1.60F),
                PartPose.rotation(0.11F, 0.0F, 0.0F));
        head.addOrReplaceChild("hood_front_peak",
                CubeListBuilder.create().texOffs(64, 22).addBox(-1.90F, -8.82F, -5.92F, 3.8F, 1.05F, 1.10F),
                PartPose.rotation(0.20F, 0.0F, 0.0F));

        // Приталенные боковые стороны капюшона
        head.addOrReplaceChild("hood_drape_right",
                CubeListBuilder.create().texOffs(64, 24).addBox(-4.95F, -8.85F, -4.95F, 1.35F, 9.35F, 9.45F),
                PartPose.rotation(0.0F, 0.0F, 0.03F));
        head.addOrReplaceChild("hood_drape_left",
                CubeListBuilder.create().texOffs(64, 24).addBox(3.60F, -8.85F, -4.95F, 1.35F, 9.35F, 9.45F),
                PartPose.rotation(0.0F, 0.0F, -0.03F));

        // Тонкие передние складки-отвороты по бокам маски
        head.addOrReplaceChild("hood_rim_fold_right",
                CubeListBuilder.create().texOffs(82, 16).addBox(-4.82F, -8.15F, -5.42F, 1.05F, 8.35F, 1.25F),
                PartPose.rotation(0.03F, 0.12F, 0.03F));
        head.addOrReplaceChild("hood_rim_fold_left",
                CubeListBuilder.create().texOffs(82, 16).addBox(3.77F, -8.15F, -5.42F, 1.05F, 8.35F, 1.25F),
                PartPose.rotation(0.03F, -0.12F, -0.03F));

        // Компактная задняя складка и короткий хвост капюшона
        head.addOrReplaceChild("hood_back_volume",
                CubeListBuilder.create().texOffs(90, 14).addBox(-4.75F, -8.85F, 2.35F, 9.5F, 9.4F, 2.45F),
                PartPose.rotation(0.06F, 0.0F, 0.0F));
        head.addOrReplaceChild("hood_back_tail_upper",
                CubeListBuilder.create().texOffs(92, 28).addBox(-3.65F, -8.05F, 3.85F, 7.3F, 6.2F, 1.50F),
                PartPose.rotation(0.16F, 0.0F, 0.0F));
        head.addOrReplaceChild("hood_back_tail_tip",
                CubeListBuilder.create().texOffs(94, 0).addBox(-2.25F, -6.55F, 4.65F, 4.5F, 3.9F, 1.05F),
                PartPose.rotation(0.24F, 0.0F, 0.0F));

        // Аккуратный нижний переход капюшона к воротнику пальто
        head.addOrReplaceChild("hood_neck_drape_right",
                CubeListBuilder.create().texOffs(92, 0).addBox(-4.80F, -0.35F, -3.75F, 1.65F, 1.25F, 7.4F),
                PartPose.ZERO);
        head.addOrReplaceChild("hood_neck_drape_left",
                CubeListBuilder.create().texOffs(92, 0).addBox(3.15F, -0.35F, -3.75F, 1.65F, 1.25F, 7.4F),
                PartPose.ZERO);
        head.addOrReplaceChild("hood_neck_drape_back",
                CubeListBuilder.create().texOffs(92, 0).addBox(-4.45F, -0.35F, 2.15F, 8.9F, 1.45F, 2.45F),
                PartPose.rotation(0.10F, 0.0F, 0.0F));

        // Глубокая тень внутри капюшона и за глазницами (Зона 4)
        head.addOrReplaceChild("inner_shadow",
                CubeListBuilder.create().texOffs(64, 48).addBox(-4.10F, -7.8F, -4.55F, 8.2F, 7.8F, 0.8F),
                PartPose.ZERO);
        head.addOrReplaceChild("hood_inner_shadow_brow",
                CubeListBuilder.create().texOffs(64, 60).addBox(-4.2F, -8.30F, -5.30F, 8.4F, 0.75F, 1.15F),
                PartPose.ZERO);

        // =====================================================================
        // 2. КОВАНАЯ ЛОБНАЯ ЧАСТЬ И НАХМУРЕННЫЕ НАДБРОВНЫЕ ДУГИ (Зона 1)
        // =====================================================================
        head.addOrReplaceChild("forehead_plate",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.75F, -8.25F, -5.05F, 7.5F, 2.5F, 1.1F),
                PartPose.rotation(-0.08F, 0.0F, 0.0F));
        head.addOrReplaceChild("forehead_crest",
                CubeListBuilder.create().texOffs(0, 10).addBox(-1.05F, -8.55F, -5.25F, 2.1F, 2.9F, 1.1F),
                PartPose.rotation(-0.05F, 0.0F, 0.0F));
        head.addOrReplaceChild("brow_right",
                CubeListBuilder.create().texOffs(18, 10).addBox(-4.15F, -6.1F, -5.4F, 3.75F, 1.3F, 1.3F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.05F, 0.14F, 0.17F));
        head.addOrReplaceChild("brow_left",
                CubeListBuilder.create().texOffs(18, 16).addBox(0.4F, -6.1F, -5.4F, 3.75F, 1.3F, 1.3F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.05F, -0.14F, -0.17F));

        // 3. Переносица и носовая полость
        head.addOrReplaceChild("nose_bridge",
                CubeListBuilder.create().texOffs(0, 20).addBox(-0.62F, -5.6F, -5.55F, 1.24F, 2.85F, 1.2F),
                PartPose.rotation(0.10F, 0.0F, 0.0F));
        head.addOrReplaceChild("nose_cavity",
                CubeListBuilder.create().texOffs(68, 60).addBox(-0.78F, -3.5F, -5.15F, 1.56F, 1.35F, 0.7F),
                PartPose.ZERO);

        // 4. Левая глазница
        head.addOrReplaceChild("left_eye_rim_outer",
                CubeListBuilder.create().texOffs(24, 24).addBox(3.15F, -5.4F, -5.2F, 1.1F, 2.4F, 1.2F),
                PartPose.rotation(0.0F, -0.18F, 0.0F));
        head.addOrReplaceChild("left_eye_rim_bottom",
                CubeListBuilder.create().texOffs(0, 28).addBox(0.75F, -3.5F, -5.25F, 2.95F, 0.9F, 1.1F),
                PartPose.rotation(0.0F, -0.12F, -0.08F));

        // 5. Телескопическая латунная линза на правом глазу
        head.addOrReplaceChild("lens_housing",
                CubeListBuilder.create().texOffs(64, 68).addBox(-3.55F, -5.45F, -5.35F, 2.7F, 2.5F, 1.0F),
                PartPose.ZERO);
        head.addOrReplaceChild("lens_brass_ring_1",
                CubeListBuilder.create().texOffs(0, 48).addBox(-3.35F, -5.25F, -6.05F, 2.3F, 2.1F, 0.85F),
                PartPose.ZERO);
        head.addOrReplaceChild("lens_brass_ring_2",
                CubeListBuilder.create().texOffs(14, 48).addBox(-3.05F, -4.95F, -6.75F, 1.7F, 1.5F, 0.8F),
                PartPose.ZERO);
        head.addOrReplaceChild("lens_glass",
                CubeListBuilder.create().texOffs(96, 48).addBox(-2.85F, -4.75F, -6.82F, 1.3F, 1.1F, 0.25F),
                PartPose.ZERO);
        head.addOrReplaceChild("lens_focus_knob",
                CubeListBuilder.create().texOffs(28, 48).addBox(-4.65F, -4.7F, -4.9F, 0.65F, 1.05F, 1.05F),
                PartPose.ZERO);

        // =====================================================================
        // 6. СКУЛЫ И СУЖЕННАЯ ЧЕЛЮСТЬ / УЗКИЙ РОТ МАСКИ
        // =====================================================================
        head.addOrReplaceChild("cheek_right",
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.35F, -3.35F, -4.95F, 2.75F, 2.75F, 1.35F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.08F, 0.30F, 0.11F));
        head.addOrReplaceChild("cheek_left",
                CubeListBuilder.create().texOffs(32, 10).addBox(1.60F, -3.35F, -4.95F, 2.75F, 2.75F, 1.35F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.08F, -0.30F, -0.11F));

        head.addOrReplaceChild("jaw_side_right",
                CubeListBuilder.create().texOffs(24, 34).addBox(-3.75F, -1.75F, -4.65F, 1.95F, 2.1F, 3.0F),
                PartPose.rotation(0.0F, 0.28F, 0.08F));
        head.addOrReplaceChild("jaw_side_left",
                CubeListBuilder.create().texOffs(40, 34).addBox(1.80F, -1.75F, -4.65F, 1.95F, 2.1F, 3.0F),
                PartPose.rotation(0.0F, -0.28F, -0.08F));

        head.addOrReplaceChild("jaw_chin_plate",
                CubeListBuilder.create().texOffs(0, 34).addBox(-1.95F, -0.65F, -5.25F, 3.9F, 1.25F, 1.35F),
                PartPose.rotation(-0.06F, 0.0F, 0.0F));

        head.addOrReplaceChild("mouth_cavity_dark",
                CubeListBuilder.create().texOffs(64, 58).addBox(-1.85F, -2.55F, -5.06F, 3.7F, 2.0F, 0.55F),
                PartPose.ZERO);

        float[] grilleXs = {-1.58F, -0.88F, -0.17F, 0.54F, 1.24F};
        for (int i = 0; i < grilleXs.length; i++) {
            head.addOrReplaceChild("mouth_bar_" + i,
                    CubeListBuilder.create().texOffs(i * 6, 96).addBox(grilleXs[i], -2.52F, -5.32F, 0.34F, 2.02F, 0.52F),
                    PartPose.ZERO);
        }

        head.addOrReplaceChild("mouth_upper_lip",
                CubeListBuilder.create().texOffs(36, 96).addBox(-2.05F, -2.85F, -5.36F, 4.1F, 0.52F, 0.62F),
                PartPose.ZERO);

        // =====================================================================
        // 7. СЕРЕБРЯНЫЕ ШВЫ И ЛАТУННЫЕ ЗАКЛЁПКИ
        // =====================================================================
        head.addOrReplaceChild("stitch_forehead_1",
                CubeListBuilder.create().texOffs(56, 96).addBox(-1.55F, -7.75F, -5.35F, 3.1F, 0.34F, 0.34F),
                PartPose.rotation(0.0F, 0.0F, 0.12F));
        head.addOrReplaceChild("stitch_forehead_2",
                CubeListBuilder.create().texOffs(56, 102).addBox(-1.35F, -6.85F, -5.35F, 2.7F, 0.34F, 0.34F),
                PartPose.rotation(0.0F, 0.0F, -0.10F));
        head.addOrReplaceChild("rivet_temple_right",
                CubeListBuilder.create().texOffs(40, 48).addBox(-4.20F, -7.15F, -4.95F, 0.6F, 0.6F, 0.5F),
                PartPose.ZERO);
        head.addOrReplaceChild("rivet_temple_left",
                CubeListBuilder.create().texOffs(46, 48).addBox(3.60F, -7.15F, -4.95F, 0.6F, 0.6F, 0.5F),
                PartPose.ZERO);
        head.addOrReplaceChild("rivet_chin_right",
                CubeListBuilder.create().texOffs(40, 56).addBox(-2.12F, -0.35F, -5.40F, 0.50F, 0.50F, 0.40F),
                PartPose.ZERO);
        head.addOrReplaceChild("rivet_chin_left",
                CubeListBuilder.create().texOffs(46, 56).addBox(1.62F, -0.35F, -5.40F, 0.50F, 0.50F, 0.40F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void renderMaskOnly(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        this.head.setPos(0.0F, 0.0F, 0.0F);
        this.head.setRotation(0.0F, 0.0F, 0.0F);
        this.head.render(poseStack, buffer, packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
