package com.warzone.drop.client;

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
 * 3D-модель тактического противогаза Warzone (надевается на голову):
 * чёрная резиновая лицевая часть, двойные зелёно-тонированные линзы,
 * центральный респиратор-клапан и два боковых сменных фильтра с зелёной полосой.
 */
public class GasMaskModel extends HumanoidModel<LivingEntity> {
    public GasMaskModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);

        // Резиновые ремни-крепления вокруг головы (зона 0,0)
        head.addOrReplaceChild("straps",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.35F, -6.8F, -4.35F, 8.7F, 3.8F, 8.7F),
                PartPose.ZERO);
        // Основная лицевая маска (зона 0,0)
        head.addOrReplaceChild("mask_face",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.2F, -6.2F, -4.85F, 8.4F, 6.2F, 1.15F),
                PartPose.ZERO);
        // Двойные защитные очки с зелёным тонированным стеклом (зона 64,0)
        head.addOrReplaceChild("lens_right",
                CubeListBuilder.create().texOffs(64, 0).addBox(-3.65F, -5.45F, -5.22F, 3.1F, 2.15F, 0.55F),
                PartPose.ZERO);
        head.addOrReplaceChild("lens_left",
                CubeListBuilder.create().texOffs(64, 16).addBox(0.55F, -5.45F, -5.22F, 3.1F, 2.15F, 0.55F),
                PartPose.ZERO);
        // Центральный выдыхательный клапан / решётка (зона 64,64)
        head.addOrReplaceChild("snout_valve",
                CubeListBuilder.create().texOffs(64, 64).addBox(-1.65F, -3.15F, -5.85F, 3.3F, 2.85F, 1.35F),
                PartPose.ZERO);
        // Два боковых цилиндрических фильтра с зелёным индикатором (зона 0,64)
        head.addOrReplaceChild("filter_right",
                CubeListBuilder.create().texOffs(0, 64).addBox(-4.75F, -2.95F, -6.15F, 2.55F, 2.55F, 2.25F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.25F, 0.0F));
        head.addOrReplaceChild("filter_left",
                CubeListBuilder.create().texOffs(0, 80).addBox(2.20F, -2.95F, -6.15F, 2.55F, 2.55F, 2.25F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.25F, 0.0F));

        return LayerDefinition.create(mesh, 128, 128);
    }
}
