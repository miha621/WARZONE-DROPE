package com.warzone.drop.client.armor;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * Детализированная объёмная 3D-модель брони «Гоуст» (v3.4.0, 128x128 UV):
 * - Вязаная балаклава + белый череп с тёмными очками заподлицо + тактические наушники с микрофоном.
 * - Серая худи с капюшоном, аккуратная песочная разгрузка из 3 подсумков, мультикам-штаны и берцы.
 */
public class GhostArmorModel extends HumanoidModel<LivingEntity> {
    private final ModelPart chestGroup;
    private final ModelPart beltGroup;
    private final ModelPart rPantsGroup, rBootGroup;
    private final ModelPart lPantsGroup, lBootGroup;

    public GhostArmorModel(ModelPart root) {
        super(root);
        this.chestGroup  = this.body.getChild("chest_group");
        this.beltGroup   = this.body.getChild("belt_group");
        this.rPantsGroup = this.rightLeg.getChild("r_pants");
        this.rBootGroup  = this.rightLeg.getChild("r_boot");
        this.lPantsGroup = this.leftLeg.getChild("l_pants");
        this.lBootGroup  = this.leftLeg.getChild("l_boot");
    }

    public void applySlotVisibility(EquipmentSlot slot) {
        this.chestGroup.visible  = (slot == EquipmentSlot.CHEST);
        this.beltGroup.visible   = (slot == EquipmentSlot.LEGS);
        this.rPantsGroup.visible = (slot == EquipmentSlot.LEGS);
        this.lPantsGroup.visible = (slot == EquipmentSlot.LEGS);
        this.rBootGroup.visible  = (slot == EquipmentSlot.FEET);
        this.lBootGroup.visible  = (slot == EquipmentSlot.FEET);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        // --- ГОЛОВА: Балаклава + маска-череп с тёмными очками + аккуратные 3D наушники ---
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, new CubeDeformation(0.30F)),
                PartPose.ZERO);
        head.addOrReplaceChild("ghost_skull_mask",
                CubeListBuilder.create().texOffs(32, 0).addBox(-3.5F, -7.5F, -4.60F, 7, 7, 1, new CubeDeformation(0.10F)),
                PartPose.ZERO);
        // Оголовье и чашки тактических наушников (плотно прилегают к вискам!)
        head.addOrReplaceChild("headset_band",
                CubeListBuilder.create().texOffs(48, 0).addBox(-4.4F, -8.65F, -1.0F, 2, 1, 2, new CubeDeformation(0.0F))
                        .texOffs(48, 0).addBox(-4.4F, -8.65F, -1.0F, 2, 1, 2),
                PartPose.ZERO);
        head.addOrReplaceChild("headset_arch",
                CubeListBuilder.create().texOffs(48, 22).addBox(-4.35F, -8.55F, -1.0F, 8, 1, 1, new CubeDeformation(0.05F)),
                PartPose.offset(0.35F, 0.0F, 0.5F));
        head.addOrReplaceChild("earmuff_l",
                CubeListBuilder.create().texOffs(48, 0).addBox(3.75F, -5.8F, -1.8F, 2, 4, 4, new CubeDeformation(-0.35F)),
                PartPose.ZERO);
        head.addOrReplaceChild("earmuff_r",
                CubeListBuilder.create().texOffs(48, 0).addBox(-5.75F, -5.8F, -1.8F, 2, 4, 4, new CubeDeformation(-0.35F)),
                PartPose.ZERO);
        head.addOrReplaceChild("headset_mic",
                CubeListBuilder.create().texOffs(48, 0).addBox(1.5F, -2.5F, -4.85F, 2, 1, 1, new CubeDeformation(-0.22F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.35F, 0.0F));

        // --- ТОРС: Серая флисовая худи + сложенный капюшон + песочная разгрузка с подсумками ---
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition chest = body.addOrReplaceChild("chest_group",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, new CubeDeformation(0.36F)),
                PartPose.ZERO);
        // Сложенный капюшон худи сзади на воротнике
        chest.addOrReplaceChild("hoodie_hood",
                CubeListBuilder.create().texOffs(40, 16).addBox(-4.0F, -0.4F, 1.9F, 8, 3, 2, new CubeDeformation(-0.08F)),
                PartPose.ZERO);
        // Тонкие лямки разгрузки на плечах
        chest.addOrReplaceChild("tan_strap_l",
                CubeListBuilder.create().texOffs(0, 48).addBox(1.85F, -0.45F, -2.45F, 2, 1, 5, new CubeDeformation(-0.12F)),
                PartPose.ZERO);
        chest.addOrReplaceChild("tan_strap_r",
                CubeListBuilder.create().texOffs(0, 48).addBox(-3.85F, -0.45F, -2.45F, 2, 1, 5, new CubeDeformation(-0.12F)),
                PartPose.ZERO);
        // 3 индивидуальных песочных подсумка на груди
        chest.addOrReplaceChild("rig_pouch_l",
                CubeListBuilder.create().texOffs(40, 22).addBox(1.1F, 4.6F, -2.95F, 2, 4, 1, new CubeDeformation(0.04F)),
                PartPose.ZERO);
        chest.addOrReplaceChild("rig_pouch_c",
                CubeListBuilder.create().texOffs(40, 22).addBox(-1.1F, 4.6F, -2.95F, 2, 4, 1, new CubeDeformation(0.04F)),
                PartPose.ZERO);
        chest.addOrReplaceChild("rig_pouch_r",
                CubeListBuilder.create().texOffs(40, 22).addBox(-3.3F, 4.6F, -2.95F, 2, 4, 1, new CubeDeformation(0.04F)),
                PartPose.ZERO);
        // Задние поясные подсумки на спине (Фото 3!)
        chest.addOrReplaceChild("back_pouches",
                CubeListBuilder.create().texOffs(48, 22).addBox(-4.0F, 8.0F, 2.15F, 8, 3, 1, new CubeDeformation(0.10F)),
                PartPose.ZERO);
        chest.addOrReplaceChild("side_pouch_l",
                CubeListBuilder.create().texOffs(42, 32).addBox(3.85F, 7.2F, -1.5F, 1, 4, 3, new CubeDeformation(-0.08F)),
                PartPose.ZERO);
        chest.addOrReplaceChild("side_pouch_r",
                CubeListBuilder.create().texOffs(42, 32).addBox(-4.85F, 7.2F, -1.5F, 1, 4, 3, new CubeDeformation(-0.08F)),
                PartPose.ZERO);

        body.addOrReplaceChild("belt_group",
                CubeListBuilder.create().texOffs(48, 22).addBox(-4.0F, 10.0F, -2.25F, 8, 2, 1, new CubeDeformation(0.05F)),
                PartPose.ZERO);

        // --- РУКИ: Приталенные серые рукава худи + TF141 нашивки + скелетные перчатки ---
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(24, 16).addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.30F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(24, 16).addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.30F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        // --- НОГИ: Мультикам-штаны + набедренная кобура/подсумок + правый песочный наколенник + ботинки ---
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        PartDefinition rPants = rightLeg.addOrReplaceChild("r_pants",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.26F)),
                PartPose.ZERO);
        rPants.addOrReplaceChild("r_holster_tan",
                CubeListBuilder.create().texOffs(42, 32).addBox(-2.75F, 1.8F, -1.5F, 1, 4, 3),
                PartPose.ZERO);
        rPants.addOrReplaceChild("r_kneepad_tan",
                CubeListBuilder.create().texOffs(32, 32).addBox(-1.8F, 4.9F, -2.65F, 4, 3, 1, new CubeDeformation(-0.18F)),
                PartPose.ZERO);
        PartDefinition rBoot = rightLeg.addOrReplaceChild("r_boot",
                CubeListBuilder.create().texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.38F)),
                PartPose.ZERO);
        rBoot.addOrReplaceChild("r_toe",
                CubeListBuilder.create().texOffs(50, 32).addBox(-2.0F, 10.3F, -2.95F, 4, 2, 1, new CubeDeformation(0.18F)),
                PartPose.ZERO);

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        PartDefinition lPants = leftLeg.addOrReplaceChild("l_pants",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.26F)),
                PartPose.ZERO);
        lPants.addOrReplaceChild("l_drop_pouch",
                CubeListBuilder.create().texOffs(42, 32).addBox(1.85F, 1.6F, -1.5F, 1, 4, 3, new CubeDeformation(0.06F)),
                PartPose.ZERO);
        PartDefinition lBoot = leftLeg.addOrReplaceChild("l_boot",
                CubeListBuilder.create().texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.38F)),
                PartPose.ZERO);
        lBoot.addOrReplaceChild("l_toe",
                CubeListBuilder.create().texOffs(50, 32).addBox(-2.0F, 10.3F, -2.95F, 4, 2, 1, new CubeDeformation(0.18F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }
}
