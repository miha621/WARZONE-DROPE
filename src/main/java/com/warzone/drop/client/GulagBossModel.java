package com.warzone.drop.client;

import com.warzone.drop.entity.GulagBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Детализированная объёмная 3D-модель Босса ГУЛАГа (по референсу) + большой пожарный топор в руке!
 * Текстура gulag_boss.png 256x256 (4x HD плотность поверх 64x64 сетки UV!).
 */
public class GulagBossModel extends EntityModel<GulagBossEntity> {
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public GulagBossModel(ModelPart root) {
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // --- ГОЛОВА: Чёрный капюшон-балаклава + объёмная металлическая хоккейная маска с зарубками! ---
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, -0.5F, 0.0F));
        // Объёмная баллистическая маска спереди (-Z) — фронт попадает точно на UV (33..41, 1..9)!
        head.addOrReplaceChild("velikan_mask",
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.15F, -7.85F, -4.95F, 8.0F, 8.0F, 1.0F, new CubeDeformation(0.15F)),
                PartPose.ZERO);
        // Боковые ремни и застёжки маски
        head.addOrReplaceChild("strap_top",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.35F, -6.4F, -4.25F, 8.7F, 1.1F, 8.5F),
                PartPose.ZERO);
        head.addOrReplaceChild("strap_low",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.35F, -2.8F, -4.25F, 8.7F, 1.0F, 8.5F),
                PartPose.ZERO);

        // --- ТОРС: Толстый бронированный воротник, разгрузка без рукавов, патроны, нож, рация, шашка, паховый щиток! ---
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.4F, 0.0F, -2.4F, 8.8F, 12.0F, 4.8F),
                PartPose.offset(0.0F, -0.5F, 0.0F));
        // Объёмный бронированный воротник вокруг шеи
        body.addOrReplaceChild("neck_collar",
                CubeListBuilder.create().texOffs(44, 32).addBox(-4.6F, -1.6F, -3.4F, 9.2F, 2.5F, 6.8F),
                PartPose.ZERO);
        // Оливковые массивные плечевые накладки без рукавов
        body.addOrReplaceChild("shoulder_l",
                CubeListBuilder.create().texOffs(52, 0).addBox(3.4F, -0.6F, -3.0F, 2.2F, 2.2F, 6.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("shoulder_r",
                CubeListBuilder.create().texOffs(52, 0).addBox(-5.6F, -0.6F, -3.0F, 2.2F, 2.2F, 6.0F),
                PartPose.ZERO);
        // Передняя бронеплита с красными полосами
        body.addOrReplaceChild("front_plate",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.1F, 1.0F, -3.3F, 8.2F, 8.5F, 1.2F),
                PartPose.ZERO);
        // Вертикальная обойма красных патронов 12-го калибра на груди (слева от центра)
        body.addOrReplaceChild("shotgun_shells",
                CubeListBuilder.create().texOffs(0, 48).addBox(0.3F, 4.2F, -4.25F, 2.2F, 5.4F, 1.1F),
                PartPose.ZERO);
        // Правый подсумок на груди
        body.addOrReplaceChild("chest_pouch_r",
                CubeListBuilder.create().texOffs(12, 48).addBox(-3.6F, 4.6F, -4.2F, 3.2F, 4.6F, 1.2F),
                PartPose.ZERO);
        // Диагональные ножны с боевым ножом на левой груди
        body.addOrReplaceChild("combat_knife",
                CubeListBuilder.create().texOffs(34, 48).addBox(-0.6F, -2.5F, -0.5F, 1.3F, 5.2F, 1.0F),
                PartPose.offsetAndRotation(1.6F, 2.5F, -3.7F, 0.0F, 0.0F, 0.42F));
        // Тактическая рация с длинной антенной на левом боку
        body.addOrReplaceChild("waist_radio",
                CubeListBuilder.create().texOffs(12, 48).addBox(3.5F, 5.2F, -2.8F, 1.8F, 3.8F, 2.2F),
                PartPose.ZERO);
        body.addOrReplaceChild("radio_antenna",
                CubeListBuilder.create().texOffs(34, 48).addBox(4.3F, 0.5F, -2.0F, 0.45F, 4.8F, 0.45F),
                PartPose.ZERO);
        // Яркая красная дымовая шашка ("CEN 43") на поясе слева спереди!
        body.addOrReplaceChild("red_canister",
                CubeListBuilder.create().texOffs(24, 48).addBox(1.5F, 9.6F, -4.25F, 2.2F, 3.6F, 2.2F),
                PartPose.ZERO);
        // Тяжёлый паховый бронещиток спереди
        body.addOrReplaceChild("groin_guard",
                CubeListBuilder.create().texOffs(44, 32).addBox(-2.8F, 10.2F, -3.45F, 5.0F, 4.2F, 1.2F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.10F, 0.0F, 0.0F));
        // Поясной оливковый подсумок сзади/сбоку
        body.addOrReplaceChild("back_pouch",
                CubeListBuilder.create().texOffs(52, 0).addBox(-4.2F, 8.2F, 2.4F, 8.4F, 3.4F, 1.8F),
                PartPose.ZERO);

        // --- ПРАВАЯ РУКА: Мускулистая голая рука в шрамах + перчатка с красным + БОЛЬШОЙ ПОЖАРНЫЙ ТОПОР! ---
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(24, 16).addBox(-3.6F, -1.8F, -2.2F, 4.4F, 8.5F, 4.4F),
                PartPose.offset(-5.4F, 1.5F, 0.0F));
        rightArm.addOrReplaceChild("r_glove",
                CubeListBuilder.create().texOffs(44, 16).addBox(-3.75F, 6.5F, -2.35F, 4.7F, 4.2F, 4.7F),
                PartPose.ZERO);

        // БОЛЬШОЙ ОБЪЁМНЫЙ ДЕТАЛИЗИРОВАННЫЙ ПОЖАРНЫЙ ТОПОР В ПРАВОЙ РУКЕ!
        PartDefinition fireAxe = rightArm.addOrReplaceChild("fire_axe",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.4F, 9.2F, -1.5F, 0.35F, 0.0F, 0.05F));
        // Длинное эргономичное деревянное топорище с чёрной прорезиненной рукоятью
        fireAxe.addOrReplaceChild("axe_handle",
                CubeListBuilder.create().texOffs(54, 48).addBox(-0.75F, -0.95F, -17.5F, 1.5F, 1.9F, 23.0F),
                PartPose.ZERO);
        fireAxe.addOrReplaceChild("axe_pommel",
                CubeListBuilder.create().texOffs(34, 48).addBox(-0.95F, -1.2F, 5.0F, 1.9F, 2.4F, 2.0F),
                PartPose.ZERO);
        // Массивная ярко-красная стальная голова пожарного топора
        fireAxe.addOrReplaceChild("axe_collar",
                CubeListBuilder.create().texOffs(44, 48).addBox(-1.35F, -2.4F, -18.2F, 2.7F, 4.8F, 4.4F),
                PartPose.ZERO);
        // Широкое красное полотно лезвия (вперёд-вниз)
        fireAxe.addOrReplaceChild("axe_blade_red",
                CubeListBuilder.create().texOffs(44, 48).addBox(-0.9F, 2.0F, -19.2F, 1.8F, 4.6F, 5.8F),
                PartPose.ZERO);
        // Заточенная сверкающая серебристая режущая кромка топора!
        fireAxe.addOrReplaceChild("axe_blade_silver",
                CubeListBuilder.create().texOffs(51, 48).addBox(-0.45F, 6.2F, -19.7F, 0.9F, 2.1F, 6.8F),
                PartPose.ZERO);
        // Острый изогнутый задний пожарный кирко-шип (крюк) с обратной стороны!
        fireAxe.addOrReplaceChild("axe_pick_base",
                CubeListBuilder.create().texOffs(44, 48).addBox(-0.85F, -5.8F, -17.6F, 1.7F, 3.6F, 2.4F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.22F, 0.0F, 0.0F));
        fireAxe.addOrReplaceChild("axe_pick_tip",
                CubeListBuilder.create().texOffs(51, 48).addBox(-0.55F, -8.4F, -16.8F, 1.1F, 3.0F, 1.5F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.35F, 0.0F, 0.0F));

        // --- ЛЕВАЯ РУКА: Мускулистая голая рука в шрамах + перчатка с красными акцентами ---
        PartDefinition leftArm = root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(24, 16).addBox(-0.8F, -1.8F, -2.2F, 4.4F, 8.5F, 4.4F),
                PartPose.offset(5.4F, 1.5F, 0.0F));
        leftArm.addOrReplaceChild("l_glove",
                CubeListBuilder.create().texOffs(44, 16).addBox(-0.95F, 6.5F, -2.35F, 4.7F, 4.2F, 4.7F),
                PartPose.ZERO);

        // --- НОГИ: Оливковые тактические штаны, боковые карманы, ОБЪЁМНЫЕ наколенники и берцы! ---
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.2F, 0.0F, -2.2F, 4.4F, 8.5F, 4.4F),
                PartPose.offset(-2.2F, 11.5F, 0.0F));
        rightLeg.addOrReplaceChild("r_thigh_pocket",
                CubeListBuilder.create().texOffs(52, 0).addBox(-2.9F, 1.4F, -1.5F, 1.0F, 3.6F, 3.0F),
                PartPose.ZERO);
        rightLeg.addOrReplaceChild("r_kneepad",
                CubeListBuilder.create().texOffs(44, 32).addBox(-1.9F, 4.6F, -3.15F, 3.8F, 3.4F, 1.3F),
                PartPose.ZERO);
        rightLeg.addOrReplaceChild("r_boot",
                CubeListBuilder.create().texOffs(24, 32).addBox(-2.4F, 8.3F, -2.8F, 4.8F, 4.2F, 5.2F),
                PartPose.ZERO);

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.2F, 0.0F, -2.2F, 4.4F, 8.5F, 4.4F),
                PartPose.offset(2.2F, 11.5F, 0.0F));
        leftLeg.addOrReplaceChild("l_thigh_pocket",
                CubeListBuilder.create().texOffs(52, 0).addBox(1.9F, 1.4F, -1.5F, 1.0F, 3.6F, 3.0F),
                PartPose.ZERO);
        leftLeg.addOrReplaceChild("l_kneepad",
                CubeListBuilder.create().texOffs(44, 32).addBox(-1.9F, 4.6F, -3.15F, 3.8F, 3.4F, 1.3F),
                PartPose.ZERO);
        leftLeg.addOrReplaceChild("l_boot",
                CubeListBuilder.create().texOffs(24, 32).addBox(-2.4F, 8.3F, -2.8F, 4.8F, 4.2F, 5.2F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(GulagBossEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);

        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.15F * limbSwingAmount;
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.15F * limbSwingAmount;

        // Уверенный тяжёлый шаг + замах большим пожарным топором при атаке!
        float swing = this.attackTime;
        float rightPitch = -0.35F + Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 0.65F * limbSwingAmount;
        float leftPitch = Mth.cos(limbSwing * 0.6662F) * 0.85F * limbSwingAmount;

        if (swing > 0.0F) {
            float chop = Mth.sin(Mth.sqrt(swing) * (float) Math.PI);
            rightPitch = -2.15F + chop * 2.35F;
            this.body.yRot = -0.25F + chop * 0.55F;
        } else {
            this.body.yRot = 0.0F;
        }

        this.rightArm.xRot = rightPitch;
        this.rightArm.zRot = 0.08F + Mth.cos(ageInTicks * 0.08F) * 0.03F;
        this.leftArm.xRot = leftPitch;
        this.leftArm.zRot = -0.08F - Mth.cos(ageInTicks * 0.08F) * 0.03F;
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay,
                               float r, float g, float b, float a) {
        // Босс чуть выше и массивнее обычного игрока (1.08x) — внушительный страж ГУЛАГа!
        ps.pushPose();
        ps.scale(1.08F, 1.08F, 1.08F);
        ps.translate(0.0F, -0.11F, 0.0F);
        this.head.render(ps, vc, light, overlay, r, g, b, a);
        this.body.render(ps, vc, light, overlay, r, g, b, a);
        this.rightArm.render(ps, vc, light, overlay, r, g, b, a);
        this.leftArm.render(ps, vc, light, overlay, r, g, b, a);
        this.rightLeg.render(ps, vc, light, overlay, r, g, b, a);
        this.leftLeg.render(ps, vc, light, overlay, r, g, b, a);
        ps.popPose();
    }
}
