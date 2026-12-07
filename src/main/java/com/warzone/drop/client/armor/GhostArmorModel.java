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
 * Объёмная 3D-модель комплекта брони «Гоуст» (по фото 3):
 * - Шлем: чёрная балаклава с объёмной белой маской-черепом и тёмными тактическими очками
 *   + 3D тактические наушники с оголовьем и микрофоном!
 * - Куртка и разгрузка: светло-серая флисовая худи с объёмным капюшоном на спине,
 *   песочная (Coyote Tan) нагрудная разгрузка с подсумками, Х-лямки и поясные подсумки на спине,
 *   тёмные нашивки на плечах и перчатки со скелетным принтом!
 * - Штаны: мультикам-штаны с песочной набедренной кобурой/подсумком, ремнями и фирменным правым наколенником!
 * - Ботинки: прочные оливково-коричневые военные ботинки.
 */
public class GhostArmorModel extends HumanoidModel<LivingEntity> {
    private final ModelPart chestGroup;
    private final ModelPart beltGroup;
    private final ModelPart rPantsGroup, rBootGroup;
    private final ModelPart lPantsGroup, lBootGroup;

    public GhostArmorModel(ModelPart root) {
        super(root);
        this.chestGroup = this.body.getChild("chest_group");
        this.beltGroup  = this.body.getChild("belt_group");
        this.rPantsGroup = this.rightLeg.getChild("r_pants");
        this.rBootGroup  = this.rightLeg.getChild("r_boot");
        this.lPantsGroup = this.leftLeg.getChild("l_pants");
        this.lBootGroup  = this.leftLeg.getChild("l_boot");
    }

    public void applySlotVisibility(EquipmentSlot slot) {
        this.chestGroup.visible = (slot == EquipmentSlot.CHEST);
        this.beltGroup.visible  = (slot == EquipmentSlot.LEGS);
        this.rPantsGroup.visible = (slot == EquipmentSlot.LEGS);
        this.lPantsGroup.visible = (slot == EquipmentSlot.LEGS);
        this.rBootGroup.visible  = (slot == EquipmentSlot.FEET);
        this.lBootGroup.visible  = (slot == EquipmentSlot.FEET);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        // --- ГОЛОВА: Чёрная балаклава + Белый череп с тёмными очками + 3D тактические наушники! ---
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.42F)),
                PartPose.ZERO);
        // Объёмная маска-череп «Гоуст» (фронт ровно на UV 33..41, 1..9!)
        head.addOrReplaceChild("ghost_skull_mask",
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -5.20F, 8.0F, 8.0F, 1.0F, new CubeDeformation(0.18F)),
                PartPose.ZERO);
        // 3D Тактические наушники (оголовье + 2 объёмные чашки + микрофон!)
        head.addOrReplaceChild("headset_band",
                CubeListBuilder.create().texOffs(52, 0).addBox(-4.7F, -8.9F, -1.2F, 9.4F, 1.1F, 2.4F),
                PartPose.ZERO);
        head.addOrReplaceChild("earmuff_r",
                CubeListBuilder.create().texOffs(52, 0).addBox(-5.6F, -5.8F, -2.0F, 1.5F, 3.8F, 3.8F),
                PartPose.ZERO);
        head.addOrReplaceChild("earmuff_l",
                CubeListBuilder.create().texOffs(52, 0).addBox(4.1F, -5.8F, -2.0F, 1.5F, 3.8F, 3.8F),
                PartPose.ZERO);
        head.addOrReplaceChild("headset_mic",
                CubeListBuilder.create().texOffs(0, 0).addBox(1.5F, -2.6F, -5.65F, 3.4F, 0.7F, 0.7F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.35F, 0.0F));

        // --- ТОРС: Серая худи с объёмным капюшоном + Песочная разгрузка + Поясные подсумки! ---
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition chest = body.addOrReplaceChild("chest_group",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.55F)),
                PartPose.ZERO);
        // Объёмный сложенный серый капюшон худи сзади на плечах (Фото 3!)
        chest.addOrReplaceChild("hoodie_hood",
                CubeListBuilder.create().texOffs(44, 16).addBox(-4.3F, -0.6F, 2.0F, 8.6F, 3.4F, 2.4F),
                PartPose.ZERO);
        // Песочная (Coyote Tan) нагрудная разгрузка с 3D подсумками под магазины
        chest.addOrReplaceChild("tan_rig_front",
                CubeListBuilder.create().texOffs(0, 48).addBox(-4.2F, 4.0F, -3.55F, 8.4F, 5.2F, 1.5F),
                PartPose.ZERO);
        chest.addOrReplaceChild("tan_strap_l",
                CubeListBuilder.create().texOffs(0, 48).addBox(2.2F, -0.5F, -2.85F, 1.6F, 4.8F, 5.7F),
                PartPose.ZERO);
        chest.addOrReplaceChild("tan_strap_r",
                CubeListBuilder.create().texOffs(0, 48).addBox(-3.8F, -0.5F, -2.85F, 1.6F, 4.8F, 5.7F),
                PartPose.ZERO);
        // Песочные подсумки на поясе сзади и по бокам (Фото 3 — вид со спины!)
        chest.addOrReplaceChild("back_pouches",
                CubeListBuilder.create().texOffs(0, 48).addBox(-4.4F, 7.6F, 2.25F, 8.8F, 3.2F, 1.65F),
                PartPose.ZERO);
        chest.addOrReplaceChild("side_pouch_l",
                CubeListBuilder.create().texOffs(0, 48).addBox(4.3F, 7.2F, -1.8F, 1.35F, 3.4F, 3.6F),
                PartPose.ZERO);
        chest.addOrReplaceChild("side_pouch_r",
                CubeListBuilder.create().texOffs(0, 48).addBox(-5.65F, 7.2F, -1.8F, 1.35F, 3.4F, 3.6F),
                PartPose.ZERO);

        // Поясной ремень для штанов
        body.addOrReplaceChild("belt_group",
                CubeListBuilder.create().texOffs(0, 48).addBox(-4.25F, 9.6F, -2.35F, 8.5F, 2.4F, 4.7F),
                PartPose.ZERO);

        // --- РУКИ: Серые рукава худи + нашивки + перчатки со скелетным принтом! ---
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(24, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.45F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(24, 16).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.45F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        // --- НОГИ: Мультикам-штаны + набедренный подсумок + кобура + фирменный песочный наколенник! ---
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        PartDefinition rPants = rightLeg.addOrReplaceChild("r_pants",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.6F, 4.0F, new CubeDeformation(0.42F)),
                PartPose.ZERO);
        // Правый фирменный песочный наколенник + набедренная кобура (как на фото 3!)
        rPants.addOrReplaceChild("r_kneepad_tan",
                CubeListBuilder.create().texOffs(44, 32).addBox(-1.85F, 4.7F, -3.05F, 3.7F, 3.2F, 1.15F),
                PartPose.ZERO);
        rPants.addOrReplaceChild("r_holster_tan",
                CubeListBuilder.create().texOffs(44, 32).addBox(-3.15F, 1.6F, -1.4F, 1.15F, 3.8F, 2.8F),
                PartPose.ZERO);
        rightLeg.addOrReplaceChild("r_boot",
                CubeListBuilder.create().texOffs(24, 32).addBox(-2.0F, 7.6F, -2.0F, 4.0F, 4.4F, 4.0F, new CubeDeformation(0.55F)),
                PartPose.ZERO);

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        PartDefinition lPants = leftLeg.addOrReplaceChild("l_pants",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.6F, 4.0F, new CubeDeformation(0.42F)),
                PartPose.ZERO);
        // Объёмный песочный тактический набедренный подсумок слева (Фото 3!)
        lPants.addOrReplaceChild("l_drop_pouch",
                CubeListBuilder.create().texOffs(44, 32).addBox(2.0F, 1.5F, -1.7F, 1.35F, 4.1F, 3.4F),
                PartPose.ZERO);
        leftLeg.addOrReplaceChild("l_boot",
                CubeListBuilder.create().texOffs(24, 32).addBox(-2.0F, 7.6F, -2.0F, 4.0F, 4.4F, 4.0F, new CubeDeformation(0.55F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }
}
