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
 * Детализированная объёмная 3D-модель брони «Никто» (v3.4.0, 128x128 UV):
 * - Аккуратная посадка без громоздких выпирающих кирпичей, в стиле Survival Instinct Armor.
 */
public class NiktoArmorModel extends HumanoidModel<LivingEntity> {
    private final ModelPart chestGroup;
    private final ModelPart groinGroup;
    private final ModelPart rPantsGroup, rBootGroup;
    private final ModelPart lPantsGroup, lBootGroup;

    public NiktoArmorModel(ModelPart root) {
        super(root);
        this.chestGroup  = this.body.getChild("chest_group");
        this.groinGroup  = this.body.getChild("groin_group");
        this.rPantsGroup = this.rightLeg.getChild("r_pants");
        this.rBootGroup  = this.rightLeg.getChild("r_boot");
        this.lPantsGroup = this.leftLeg.getChild("l_pants");
        this.lBootGroup  = this.leftLeg.getChild("l_boot");
    }

    public void applySlotVisibility(EquipmentSlot slot) {
        this.chestGroup.visible  = (slot == EquipmentSlot.CHEST);
        this.groinGroup.visible  = (slot == EquipmentSlot.LEGS);
        this.rPantsGroup.visible = (slot == EquipmentSlot.LEGS);
        this.lPantsGroup.visible = (slot == EquipmentSlot.LEGS);
        this.rBootGroup.visible  = (slot == EquipmentSlot.FEET);
        this.lBootGroup.visible  = (slot == EquipmentSlot.FEET);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        // --- ГОЛОВА: Плотно облегающий капюшон + баллистическая маска «Никто» заподлицо ---
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, new CubeDeformation(0.32F)),
                PartPose.ZERO);
        head.addOrReplaceChild("nikto_mask",
                CubeListBuilder.create().texOffs(32, 0).addBox(-3.5F, -7.5F, -4.65F, 7, 7, 1, new CubeDeformation(0.12F)),
                PartPose.ZERO);
        head.addOrReplaceChild("ear_guard_l",
                CubeListBuilder.create().texOffs(48, 0).addBox(3.85F, -5.6F, -2.0F, 1, 4, 4),
                PartPose.ZERO);
        head.addOrReplaceChild("ear_guard_r",
                CubeListBuilder.create().texOffs(48, 0).addBox(-4.85F, -5.6F, -2.0F, 1, 4, 4),
                PartPose.ZERO);

        // --- ТОРС: Бронежилет MP-0, 3 магазина на груди, граната, воротник, нож и кукри на спине ---
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition chest = body.addOrReplaceChild("chest_group",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, new CubeDeformation(0.38F)),
                PartPose.ZERO);
        chest.addOrReplaceChild("collar",
                CubeListBuilder.create().texOffs(48, 16).addBox(-4.0F, -1.2F, -2.5F, 8, 2, 5, new CubeDeformation(0.08F)),
                PartPose.ZERO);
        // 3 аккуратных индивидуальных подсумка MOLLE спереди
        chest.addOrReplaceChild("pouch_l",
                CubeListBuilder.create().texOffs(40, 16).addBox(1.15F, 6.2F, -2.95F, 2, 4, 1, new CubeDeformation(0.05F)),
                PartPose.ZERO);
        chest.addOrReplaceChild("pouch_c",
                CubeListBuilder.create().texOffs(40, 16).addBox(-1.1F, 6.2F, -2.95F, 2, 4, 1, new CubeDeformation(0.05F)),
                PartPose.ZERO);
        chest.addOrReplaceChild("pouch_r",
                CubeListBuilder.create().texOffs(40, 16).addBox(-3.35F, 6.2F, -2.95F, 2, 4, 1, new CubeDeformation(0.05F)),
                PartPose.ZERO);
        // Оливковая осколочная граната на груди слева
        chest.addOrReplaceChild("frag_grenade",
                CubeListBuilder.create().texOffs(50, 32).addBox(-2.8F, 4.1F, -3.25F, 2, 2, 2, new CubeDeformation(-0.15F)),
                PartPose.ZERO);
        // Боковые подсумки
        chest.addOrReplaceChild("side_pouch_l",
                CubeListBuilder.create().texOffs(42, 32).addBox(3.85F, 6.8F, -1.5F, 1, 4, 3),
                PartPose.ZERO);
        chest.addOrReplaceChild("side_pouch_r",
                CubeListBuilder.create().texOffs(42, 32).addBox(-4.85F, 6.8F, -1.5F, 1, 4, 3),
                PartPose.ZERO);
        // Диагональный нож и кукри в ножнах на спине (плотно прилегают к бронежилету!)
        chest.addOrReplaceChild("back_knife",
                CubeListBuilder.create().texOffs(20, 48).addBox(-0.5F, -2.5F, -0.4F, 1, 5, 1),
                PartPose.offsetAndRotation(2.2F, 3.2F, 2.55F, 0.0F, 0.0F, 0.42F));
        chest.addOrReplaceChild("back_kukri",
                CubeListBuilder.create().texOffs(0, 48).addBox(-4.0F, 9.2F, 2.35F, 8, 2, 1, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.06F));

        // Паховый бронещиток (слот штанов)
        PartDefinition groin = body.addOrReplaceChild("groin_group",
                CubeListBuilder.create().texOffs(32, 32).addBox(-2.0F, 10.6F, -2.75F, 4, 3, 1, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.06F, 0.0F, 0.0F));
        groin.addOrReplaceChild("belt_back",
                CubeListBuilder.create().texOffs(0, 48).addBox(-4.0F, 10.0F, -2.2F, 8, 2, 1),
                PartPose.ZERO);

        // --- РУКИ: Приталенные оливковые рукава + чёрные перчатки ---
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(24, 16).addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.30F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(24, 16).addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.30F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        // --- НОГИ: Штаны + набедренные кобуры + объёмные наколенники + детализированные берцы ---
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        PartDefinition rPants = rightLeg.addOrReplaceChild("r_pants",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.26F)),
                PartPose.ZERO);
        rPants.addOrReplaceChild("r_holster",
                CubeListBuilder.create().texOffs(42, 32).addBox(-2.75F, 1.8F, -1.5F, 1, 4, 3),
                PartPose.ZERO);
        rPants.addOrReplaceChild("r_kneepad",
                CubeListBuilder.create().texOffs(32, 32).addBox(-1.75F, 4.9F, -2.65F, 4, 3, 1, new CubeDeformation(-0.18F)),
                PartPose.ZERO);
        PartDefinition rBoot = rightLeg.addOrReplaceChild("r_boot",
                CubeListBuilder.create().texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.38F)),
                PartPose.ZERO);
        rBoot.addOrReplaceChild("r_toe",
                CubeListBuilder.create().texOffs(26, 48).addBox(-2.0F, 10.3F, -2.95F, 4, 2, 1, new CubeDeformation(0.18F)),
                PartPose.ZERO);

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        PartDefinition lPants = leftLeg.addOrReplaceChild("l_pants",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.26F)),
                PartPose.ZERO);
        lPants.addOrReplaceChild("l_holster",
                CubeListBuilder.create().texOffs(42, 32).addBox(1.75F, 1.8F, -1.5F, 1, 4, 3),
                PartPose.ZERO);
        lPants.addOrReplaceChild("l_kneepad",
                CubeListBuilder.create().texOffs(32, 32).addBox(-2.25F, 4.9F, -2.65F, 4, 3, 1, new CubeDeformation(-0.18F)),
                PartPose.ZERO);
        PartDefinition lBoot = leftLeg.addOrReplaceChild("l_boot",
                CubeListBuilder.create().texOffs(16, 32).addBox(-2.0F, 7.0F, -2.0F, 4, 5, 4, new CubeDeformation(0.38F)),
                PartPose.ZERO);
        lBoot.addOrReplaceChild("l_toe",
                CubeListBuilder.create().texOffs(26, 48).addBox(-2.0F, 10.3F, -2.95F, 4, 2, 1, new CubeDeformation(0.18F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }
}
