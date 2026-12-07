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
 * Доработанная детализированная 3D-модель Босса ГУЛАГа (v3.4.0, 128x128 UV):
 * - Плотная посадка маски с зарубками, аккуратный бронированный воротник, патронташ 12-го калибра,
 *   нож, рация, красная дымовая шашка, паховый щиток, наколенники, берцы с носком и пожарный топор!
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

        // --- ГОЛОВА: Чёрный капюшон с ремнями + маска Великана заподлицо ---
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        head.addOrReplaceChild("velikan_mask",
                CubeListBuilder.create().texOffs(32, 0).addBox(-3.5F, -7.5F, -4.65F, 7, 7, 1, new CubeDeformation(0.15F)),
                PartPose.ZERO);

        // --- ТОРС: Бронированный воротник, плечевые лямки, патроны 12к, нож, рация, шашка, паховый щиток ---
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.25F, 0.0F, -2.25F, 8, 12, 4, new CubeDeformation(0.28F)),
                PartPose.offset(0.25F, 0.0F, 0.25F));
        body.addOrReplaceChild("neck_collar",
                CubeListBuilder.create().texOffs(48, 16).addBox(-4.25F, -1.2F, -2.75F, 8, 2, 6, new CubeDeformation(-0.15F)),
                PartPose.ZERO);
        body.addOrReplaceChild("shoulder_l",
                CubeListBuilder.create().texOffs(48, 0).addBox(3.1F, -0.5F, -2.9F, 2, 2, 6, new CubeDeformation(-0.10F)),
                PartPose.ZERO);
        body.addOrReplaceChild("shoulder_r",
                CubeListBuilder.create().texOffs(48, 0).addBox(-5.6F, -0.5F, -2.9F, 2, 2, 6, new CubeDeformation(-0.10F)),
                PartPose.ZERO);
        // Вертикальный патронташ (красные патроны + латунь)
        body.addOrReplaceChild("shotgun_shells",
                CubeListBuilder.create().texOffs(40, 16).addBox(0.4F, 4.4F, -3.25F, 2, 5, 1),
                PartPose.ZERO);
        // Правый нагрудный подсумок
        body.addOrReplaceChild("chest_pouch_r",
                CubeListBuilder.create().texOffs(54, 32).addBox(-3.4F, 5.2F, -3.2F, 2, 4, 2, new CubeDeformation(-0.20F)),
                PartPose.ZERO);
        // Диагональный нож на груди
        body.addOrReplaceChild("combat_knife",
                CubeListBuilder.create().texOffs(54, 32).addBox(-0.6F, -2.0F, -0.4F, 2, 4, 2, new CubeDeformation(-0.45F)),
                PartPose.offsetAndRotation(1.6F, 2.5F, -2.8F, 0.0F, 0.0F, 0.42F));
        // Рация и антенна на левом боку
        body.addOrReplaceChild("waist_radio",
                CubeListBuilder.create().texOffs(54, 32).addBox(3.55F, 5.4F, -1.8F, 2, 4, 2, new CubeDeformation(-0.25F)),
                PartPose.ZERO);
        body.addOrReplaceChild("radio_antenna",
                CubeListBuilder.create().texOffs(54, 32).addBox(4.3F, 1.2F, -1.1F, 2, 4, 2, new CubeDeformation(-0.78F)),
                PartPose.ZERO);
        // Красная дымовая шашка "CEN 43" на поясе спереди слева
        body.addOrReplaceChild("red_canister",
                CubeListBuilder.create().texOffs(44, 32).addBox(1.4F, 9.2F, -3.3F, 2, 3, 2, new CubeDeformation(-0.12F)),
                PartPose.ZERO);
        // Паховый бронещиток
        body.addOrReplaceChild("groin_guard",
                CubeListBuilder.create().texOffs(32, 32).addBox(-2.25F, 10.6F, -2.95F, 4, 3, 1, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.06F, 0.0F, 0.0F));
        // Поясной оливковый подсумок сзади
        body.addOrReplaceChild("back_pouch",
                CubeListBuilder.create().texOffs(80, 48).addBox(-4.25F, 8.2F, 1.9F, 8, 3, 2, new CubeDeformation(-0.12F)),
                PartPose.ZERO);

        // --- РУКИ + БОЛЬШОЙ ПОЖАРНЫЙ ТОПОР ---
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(24, 16).addBox(-3.4F, -1.6F, -2.0F, 4, 11, 4, new CubeDeformation(0.15F)),
                PartPose.offset(-5.2F, 1.6F, 0.0F));

        PartDefinition fireAxe = rightArm.addOrReplaceChild("fire_axe",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.3F, 8.6F, -1.4F, 0.35F, 0.0F, 0.05F));
        fireAxe.addOrReplaceChild("axe_handle",
                CubeListBuilder.create().texOffs(0, 48).addBox(-1.0F, -1.0F, -17.0F, 2, 2, 22, new CubeDeformation(-0.32F)),
                PartPose.ZERO);
        fireAxe.addOrReplaceChild("axe_head_red",
                CubeListBuilder.create().texOffs(48, 48).addBox(-1.5F, -1.2F, -17.5F, 3, 5, 4, new CubeDeformation(-0.15F)),
                PartPose.ZERO);
        fireAxe.addOrReplaceChild("axe_blade_silver",
                CubeListBuilder.create().texOffs(64, 48).addBox(-0.5F, 3.6F, -18.5F, 1, 2, 6, new CubeDeformation(-0.08F)),
                PartPose.ZERO);
        fireAxe.addOrReplaceChild("axe_pick",
                CubeListBuilder.create().texOffs(48, 48).addBox(-1.5F, -4.6F, -17.0F, 3, 5, 4, new CubeDeformation(-0.55F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.25F, 0.0F, 0.0F));

        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(24, 16).addBox(-0.6F, -1.6F, -2.0F, 4, 11, 4, new CubeDeformation(0.15F)),
                PartPose.offset(5.2F, 1.6F, 0.0F));

        // --- НОГИ: Оливковые штаны, наколенники и берцы с носком ---
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.18F)),
                PartPose.offset(-2.05F, 12.0F, 0.0F));
        rightLeg.addOrReplaceChild("r_kneepad",
                CubeListBuilder.create().texOffs(32, 32).addBox(-2.0F, 4.9F, -2.65F, 4, 3, 1, new CubeDeformation(-0.15F)),
                PartPose.ZERO);
        rightLeg.addOrReplaceChild("r_boot",
                CubeListBuilder.create().texOffs(16, 32).addBox(-2.0F, 8.0F, -2.0F, 4, 4, 4, new CubeDeformation(0.30F)),
                PartPose.ZERO);
        rightLeg.addOrReplaceChild("r_toe",
                CubeListBuilder.create().texOffs(102, 48).addBox(-2.0F, 10.2F, -2.95F, 4, 2, 1, new CubeDeformation(0.14F)),
                PartPose.ZERO);

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.18F)),
                PartPose.offset(2.05F, 12.0F, 0.0F));
        leftLeg.addOrReplaceChild("l_kneepad",
                CubeListBuilder.create().texOffs(32, 32).addBox(-2.0F, 4.9F, -2.65F, 4, 3, 1, new CubeDeformation(-0.15F)),
                PartPose.ZERO);
        leftLeg.addOrReplaceChild("l_boot",
                CubeListBuilder.create().texOffs(16, 32).addBox(-2.0F, 8.0F, -2.0F, 4, 4, 4, new CubeDeformation(0.30F)),
                PartPose.ZERO);
        leftLeg.addOrReplaceChild("l_toe",
                CubeListBuilder.create().texOffs(102, 48).addBox(-2.0F, 10.2F, -2.95F, 4, 2, 1, new CubeDeformation(0.14F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(GulagBossEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);

        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.15F * limbSwingAmount;
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.15F * limbSwingAmount;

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
        ps.pushPose();
        ps.scale(1.06F, 1.06F, 1.06F);
        ps.translate(0.0F, -0.08F, 0.0F);
        this.head.render(ps, vc, light, overlay, r, g, b, a);
        this.body.render(ps, vc, light, overlay, r, g, b, a);
        this.rightArm.render(ps, vc, light, overlay, r, g, b, a);
        this.leftArm.render(ps, vc, light, overlay, r, g, b, a);
        this.rightLeg.render(ps, vc, light, overlay, r, g, b, a);
        this.leftLeg.render(ps, vc, light, overlay, r, g, b, a);
        ps.popPose();
    }
}
