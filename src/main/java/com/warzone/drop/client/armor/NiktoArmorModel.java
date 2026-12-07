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
 * Объёмная 3D-модель комплекта брони «Никто» (по фото 2):
 * - Шлем: чёрная обмотанная балаклава + гладкая тёмно-серая баллистическая маска с клёпками и ремнями.
 * - Бронежилет: тяжёлая чёрная MOLLE-разгрузка с патчем MP-0, гранатой, подсумками,
 *   оливковыми рукавами с чёрными ремнями и перчатками, крестообразными ремнями на спине,
 *   диагональным ножом и изогнутым кукри/мачете в ножнах на пояснице!
 * - Штаны: паховый бронещиток с надписью, оливковые штаны, набедренные кобуры и объёмные чёрные наколенники.
 * - Ботинки: высокие тёмно-коричневые военные берцы.
 */
public class NiktoArmorModel extends HumanoidModel<LivingEntity> {
    private final ModelPart chestGroup;
    private final ModelPart groinGroup;
    private final ModelPart rPantsGroup, rBootGroup;
    private final ModelPart lPantsGroup, lBootGroup;

    public NiktoArmorModel(ModelPart root) {
        super(root);
        this.chestGroup = this.body.getChild("chest_group");
        this.groinGroup = this.body.getChild("groin_group");
        this.rPantsGroup = this.rightLeg.getChild("r_pants");
        this.rBootGroup  = this.rightLeg.getChild("r_boot");
        this.lPantsGroup = this.leftLeg.getChild("l_pants");
        this.lBootGroup  = this.leftLeg.getChild("l_boot");
    }

    public void applySlotVisibility(EquipmentSlot slot) {
        this.chestGroup.visible = (slot == EquipmentSlot.CHEST);
        this.groinGroup.visible = (slot == EquipmentSlot.LEGS);
        this.rPantsGroup.visible = (slot == EquipmentSlot.LEGS);
        this.lPantsGroup.visible = (slot == EquipmentSlot.LEGS);
        this.rBootGroup.visible  = (slot == EquipmentSlot.FEET);
        this.lBootGroup.visible  = (slot == EquipmentSlot.FEET);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        // --- ГОЛОВА: Чёрный капюшон + гладкая баллистическая маска «Никто» ---
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.45F)),
                PartPose.ZERO);
        // Объёмная баллистическая лицевая маска (фронт ровно на UV 33..41, 1..9!)
        head.addOrReplaceChild("nikto_mask",
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -5.25F, 8.0F, 8.0F, 1.0F, new CubeDeformation(0.22F)),
                PartPose.ZERO);
        // Боковые защитные крепления и ушные щитки
        head.addOrReplaceChild("ear_guard_l",
                CubeListBuilder.create().texOffs(52, 0).addBox(4.2F, -5.6F, -2.4F, 0.9F, 3.6F, 4.2F),
                PartPose.ZERO);
        head.addOrReplaceChild("ear_guard_r",
                CubeListBuilder.create().texOffs(52, 0).addBox(-5.1F, -5.6F, -2.4F, 0.9F, 3.6F, 4.2F),
                PartPose.ZERO);

        // --- ТОРС (Разделён на chest_group для нагрудника и groin_group для штанов!) ---
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition chest = body.addOrReplaceChild("chest_group",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.55F)),
                PartPose.ZERO);
        // Высокий тактический воротник MP-0
        chest.addOrReplaceChild("collar",
                CubeListBuilder.create().texOffs(44, 16).addBox(-4.4F, -1.2F, -2.9F, 8.8F, 2.0F, 5.8F),
                PartPose.ZERO);
        // 3D Передние MOLLE-подсумки и граната на груди
        chest.addOrReplaceChild("mag_pouch_l",
                CubeListBuilder.create().texOffs(0, 48).addBox(0.5F, 5.4F, -3.55F, 3.2F, 4.2F, 1.3F),
                PartPose.ZERO);
        chest.addOrReplaceChild("mag_pouch_r",
                CubeListBuilder.create().texOffs(0, 48).addBox(-3.7F, 5.4F, -3.55F, 3.2F, 4.2F, 1.3F),
                PartPose.ZERO);
        chest.addOrReplaceChild("frag_grenade",
                CubeListBuilder.create().texOffs(14, 48).addBox(-2.2F, 4.2F, -4.15F, 1.8F, 2.4F, 1.8F),
                PartPose.ZERO);
        // Боковые подсумки на поясе
        chest.addOrReplaceChild("side_pouch_l",
                CubeListBuilder.create().texOffs(44, 16).addBox(4.3F, 6.8F, -2.1F, 1.3F, 3.8F, 4.0F),
                PartPose.ZERO);
        chest.addOrReplaceChild("side_pouch_r",
                CubeListBuilder.create().texOffs(44, 16).addBox(-5.6F, 6.8F, -2.1F, 1.3F, 3.8F, 4.0F),
                PartPose.ZERO);
        // Объёмные крестообразные ремни + диагональный нож на спине + кукри на пояснице (Фото 2!)
        chest.addOrReplaceChild("back_knife",
                CubeListBuilder.create().texOffs(24, 48).addBox(-0.65F, -2.8F, -0.5F, 1.3F, 5.6F, 1.0F),
                PartPose.offsetAndRotation(2.4F, 3.2F, 3.05F, 0.0F, 0.0F, 0.45F));
        chest.addOrReplaceChild("back_kukri_sheath",
                CubeListBuilder.create().texOffs(24, 48).addBox(-5.4F, 9.2F, 2.75F, 10.6F, 1.6F, 1.1F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.08F));
        chest.addOrReplaceChild("back_kukri_handle",
                CubeListBuilder.create().texOffs(44, 16).addBox(4.8F, 8.6F, 2.7F, 2.8F, 1.3F, 1.1F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.18F));

        // Паховый бронещиток (виден когда надеты штаны!)
        PartDefinition groin = body.addOrReplaceChild("groin_group",
                CubeListBuilder.create().texOffs(44, 16).addBox(-4.2F, 9.5F, -2.35F, 8.4F, 2.7F, 4.7F),
                PartPose.ZERO);
        groin.addOrReplaceChild("groin_flap",
                CubeListBuilder.create().texOffs(44, 32).addBox(-2.5F, 10.8F, -3.15F, 5.0F, 3.8F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.08F, 0.0F, 0.0F));

        // --- РУКИ: Тёмно-оливковые рукава, чёрные бицепс-ремни, плечевые накладки и перчатки ---
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(24, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.45F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rightArm.addOrReplaceChild("r_bicep_strap",
                CubeListBuilder.create().texOffs(44, 16).addBox(-3.55F, 2.2F, -2.55F, 5.1F, 1.6F, 5.1F),
                PartPose.ZERO);

        PartDefinition leftArm = root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(24, 16).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.45F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        leftArm.addOrReplaceChild("l_bicep_strap",
                CubeListBuilder.create().texOffs(44, 16).addBox(-1.55F, 2.2F, -2.55F, 5.1F, 1.6F, 5.1F),
                PartPose.ZERO);

        // --- НОГИ (Разделены на r_pants / r_boot и l_pants / l_boot!) ---
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        PartDefinition rPants = rightLeg.addOrReplaceChild("r_pants",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.6F, 4.0F, new CubeDeformation(0.42F)),
                PartPose.ZERO);
        rPants.addOrReplaceChild("r_holster",
                CubeListBuilder.create().texOffs(44, 16).addBox(-3.1F, 1.4F, -1.6F, 1.1F, 4.0F, 3.2F),
                PartPose.ZERO);
        rPants.addOrReplaceChild("r_kneepad",
                CubeListBuilder.create().texOffs(44, 32).addBox(-1.8F, 4.8F, -3.0F, 3.6F, 3.0F, 1.1F),
                PartPose.ZERO);
        rightLeg.addOrReplaceChild("r_boot",
                CubeListBuilder.create().texOffs(24, 32).addBox(-2.0F, 7.6F, -2.0F, 4.0F, 4.4F, 4.0F, new CubeDeformation(0.55F)),
                PartPose.ZERO);

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        PartDefinition lPants = leftLeg.addOrReplaceChild("l_pants",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.6F, 4.0F, new CubeDeformation(0.42F)),
                PartPose.ZERO);
        lPants.addOrReplaceChild("l_holster",
                CubeListBuilder.create().texOffs(44, 16).addBox(2.0F, 1.4F, -1.6F, 1.1F, 4.0F, 3.2F),
                PartPose.ZERO);
        lPants.addOrReplaceChild("l_kneepad",
                CubeListBuilder.create().texOffs(44, 32).addBox(-1.8F, 4.8F, -3.0F, 3.6F, 3.0F, 1.1F),
                PartPose.ZERO);
        leftLeg.addOrReplaceChild("l_boot",
                CubeListBuilder.create().texOffs(24, 32).addBox(-2.0F, 7.6F, -2.0F, 4.0F, 4.4F, 4.0F, new CubeDeformation(0.55F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }
}
