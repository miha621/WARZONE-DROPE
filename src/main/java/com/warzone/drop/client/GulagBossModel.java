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
 * Страшный и грозный 3D Босс-Палач ГУЛАГа (v3.4.2, 512x512 HD поверх 128x128 UV):
 * - Массивная высокая фигура (1.12x), насупленная баллистическая маска с кровавым пятном,
 *   холодным красным отблеском в чёрных глазницах и белыми зарубками убийств на подбородке!
 * - Высокий бронированный воротник, наклонные наплечники, 6 отдельных 3D патронов 12-го калибра,
 *   боевой нож с гардой, рация с антенной, красная дымовая шашка CEN 43, паховый бронещиток,
 *   шрамы на руках и огромный окровавленный 10-детальный пожарный топор!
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

        // --- ГОЛОВА: Чёрный капюшон с пряжками + страшная насупленная маска с зарубками! ---
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8),
                PartPose.offset(0.0F, -0.5F, 0.0F));
        head.addOrReplaceChild("velikan_mask",
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -7.85F, -4.65F, 8, 8, 1, new CubeDeformation(0.14F)),
                PartPose.ZERO);
        // Насупленный наклонный налобный козырёк маски (придаёт злой, угрожающий взгляд!)
        head.addOrReplaceChild("mask_brow",
                CubeListBuilder.create().texOffs(52, 0).addBox(-4.0F, -1.0F, -0.5F, 8, 2, 1, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(0.0F, -6.55F, -4.75F, 0.22F, 0.0F, 0.0F));
        // Боковые скошенные бронекрылья маски по скулам
        head.addOrReplaceChild("mask_cheek_l",
                CubeListBuilder.create().texOffs(72, 0).addBox(0.0F, -3.0F, -1.0F, 1, 6, 2, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(3.75F, -3.6F, -3.55F, 0.0F, 0.28F, 0.0F));
        head.addOrReplaceChild("mask_cheek_r",
                CubeListBuilder.create().texOffs(72, 0).addBox(-1.0F, -3.0F, -1.0F, 1, 6, 2, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(-3.75F, -3.6F, -3.55F, 0.0F, -0.28F, 0.0F));

        // --- ТОРС: Тяжёлая разгрузка, высокий воротник, наклонные наплечники, 6 патронов 12к, нож, рация, шашка! ---
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.5F, 0.0F, -2.5F, 9, 12, 5),
                PartPose.offset(0.0F, -0.5F, 0.0F));
        body.addOrReplaceChild("neck_collar",
                CubeListBuilder.create().texOffs(80, 0).addBox(-4.5F, -2.0F, -3.5F, 9, 3, 7, new CubeDeformation(0.10F)),
                PartPose.ZERO);
        body.addOrReplaceChild("shoulder_l",
                CubeListBuilder.create().texOffs(112, 0).addBox(-1.0F, -1.0F, -3.0F, 2, 2, 6, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(4.65F, 0.45F, 0.0F, 0.0F, 0.0F, 0.22F));
        body.addOrReplaceChild("shoulder_r",
                CubeListBuilder.create().texOffs(112, 0).addBox(-1.0F, -1.0F, -3.0F, 2, 2, 6, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(-4.65F, 0.45F, 0.0F, 0.0F, 0.0F, -0.22F));
        body.addOrReplaceChild("front_plate",
                CubeListBuilder.create().texOffs(70, 16).addBox(-4.0F, 1.0F, -3.35F, 8, 8, 1, new CubeDeformation(0.14F)),
                PartPose.ZERO);

        // 6 отдельных объёмных 3D-патронов 12-го калибра (красная гильза + латунь) в патронташе на груди!
        for (int s = 0; s < 6; s++) {
            body.addOrReplaceChild("shell_" + s,
                    CubeListBuilder.create().texOffs(90, 16).addBox(-1.0F, -0.5F, -0.5F, 2, 1, 1, new CubeDeformation(-0.10F)),
                    PartPose.offset(1.25F, 4.45F + s * 0.92F, -4.18F));
        }

        body.addOrReplaceChild("chest_pouch_r",
                CubeListBuilder.create().texOffs(98, 16).addBox(-3.65F, 4.4F, -4.3F, 3, 5, 1, new CubeDeformation(0.10F)),
                PartPose.ZERO);
        // Диагональный боевой нож с гардой на левой груди
        body.addOrReplaceChild("knife_sheath",
                CubeListBuilder.create().texOffs(64, 36).addBox(-1.0F, -2.5F, -1.0F, 2, 5, 2, new CubeDeformation(-0.46F)),
                PartPose.offsetAndRotation(1.65F, 2.55F, -3.85F, 0.0F, 0.0F, 0.44F));
        body.addOrReplaceChild("knife_guard",
                CubeListBuilder.create().texOffs(70, 68).addBox(-1.5F, -1.0F, -1.5F, 3, 2, 3, new CubeDeformation(-0.75F)),
                PartPose.offsetAndRotation(2.25F, 1.25F, -3.85F, 0.0F, 0.0F, 0.44F));

        // Рация и длинная антенна на левом боку + красная дымовая шашка "CEN 43"
        body.addOrReplaceChild("waist_radio",
                CubeListBuilder.create().texOffs(64, 36).addBox(3.55F, 4.8F, -2.7F, 2, 5, 2, new CubeDeformation(-0.10F)),
                PartPose.ZERO);
        body.addOrReplaceChild("radio_antenna",
                CubeListBuilder.create().texOffs(64, 36).addBox(3.65F, 0.1F, -2.5F, 2, 5, 2, new CubeDeformation(-0.78F)),
                PartPose.ZERO);
        body.addOrReplaceChild("red_canister",
                CubeListBuilder.create().texOffs(54, 36).addBox(1.5F, 9.3F, -4.28F, 2, 4, 2, new CubeDeformation(0.10F)),
                PartPose.ZERO);
        body.addOrReplaceChild("groin_guard",
                CubeListBuilder.create().texOffs(40, 36).addBox(-2.5F, 10.2F, -3.45F, 5, 4, 1, new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.10F, 0.0F, 0.0F));
        body.addOrReplaceChild("back_pack",
                CubeListBuilder.create().texOffs(74, 36).addBox(-4.0F, 6.8F, 2.45F, 8, 4, 3, new CubeDeformation(0.12F)),
                PartPose.ZERO);

        // --- ПРАВАЯ РУКА: Мускулистая рука в шрамах + перчатка + ОГРОМНЫЙ 10-ДЕТАЛЬНЫЙ ПОЖАРНЫЙ ТОПОР! ---
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(30, 16).addBox(-3.5F, -1.8F, -2.0F, 4, 9, 4, new CubeDeformation(0.26F)),
                PartPose.offset(-5.6F, 1.5F, 0.0F));
        rightArm.addOrReplaceChild("r_glove",
                CubeListBuilder.create().texOffs(48, 16).addBox(-3.95F, 6.7F, -2.5F, 5, 4, 5, new CubeDeformation(-0.12F)),
                PartPose.ZERO);

        PartDefinition fireAxe = rightArm.addOrReplaceChild("fire_axe",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.45F, 9.2F, -1.5F, 0.35F, 0.0F, 0.05F));
        fireAxe.addOrReplaceChild("axe_handle",
                CubeListBuilder.create().texOffs(0, 56).addBox(-1.0F, -1.0F, -18.5F, 2, 2, 24, new CubeDeformation(-0.20F)),
                PartPose.ZERO);
        fireAxe.addOrReplaceChild("axe_pommel",
                CubeListBuilder.create().texOffs(70, 68).addBox(-1.5F, -1.0F, 4.8F, 3, 2, 3, new CubeDeformation(-0.35F)),
                PartPose.ZERO);
        fireAxe.addOrReplaceChild("axe_steel_ring",
                CubeListBuilder.create().texOffs(70, 68).addBox(-1.5F, -1.0F, -15.2F, 3, 2, 3, new CubeDeformation(-0.25F)),
                PartPose.ZERO);
        fireAxe.addOrReplaceChild("axe_collar",
                CubeListBuilder.create().texOffs(54, 56).addBox(-1.5F, -2.6F, -19.2F, 3, 5, 4, new CubeDeformation(-0.08F)),
                PartPose.ZERO);
        fireAxe.addOrReplaceChild("axe_blade_red",
                CubeListBuilder.create().texOffs(70, 56).addBox(-1.0F, 1.9F, -20.2F, 2, 5, 6, new CubeDeformation(-0.05F)),
                PartPose.ZERO);
        fireAxe.addOrReplaceChild("axe_blade_silver",
                CubeListBuilder.create().texOffs(88, 56).addBox(-0.5F, 6.4F, -20.8F, 1, 2, 7, new CubeDeformation(-0.02F)),
                PartPose.ZERO);
        fireAxe.addOrReplaceChild("axe_pick_base",
                CubeListBuilder.create().texOffs(106, 56).addBox(-1.0F, -6.0F, -18.6F, 2, 4, 3, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.24F, 0.0F, 0.0F));
        fireAxe.addOrReplaceChild("axe_pick_tip",
                CubeListBuilder.create().texOffs(88, 56).addBox(-0.5F, -8.6F, -17.7F, 1, 2, 3, new CubeDeformation(-0.06F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.38F, 0.0F, 0.0F));

        // --- ЛЕВАЯ РУКА: Мускулистая голая рука в шрамах + перчатка с красным ---
        PartDefinition leftArm = root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(30, 16).addBox(-0.5F, -1.8F, -2.0F, 4, 9, 4, new CubeDeformation(0.26F)),
                PartPose.offset(5.6F, 1.5F, 0.0F));
        leftArm.addOrReplaceChild("l_glove",
                CubeListBuilder.create().texOffs(48, 16).addBox(-1.05F, 6.7F, -2.5F, 5, 4, 5, new CubeDeformation(-0.12F)),
                PartPose.ZERO);

        // --- НОГИ: Оливковые штаны, карманы, наколенники и массивные берцы с носками ---
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(0, 36).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.22F)),
                PartPose.offset(-2.25F, 11.5F, 0.0F));
        rightLeg.addOrReplaceChild("r_thigh_pocket",
                CubeListBuilder.create().texOffs(100, 36).addBox(-2.95F, 1.4F, -1.5F, 1, 4, 3),
                PartPose.ZERO);
        rightLeg.addOrReplaceChild("r_kneepad",
                CubeListBuilder.create().texOffs(40, 36).addBox(-2.5F, 4.4F, -3.15F, 5, 4, 1, new CubeDeformation(-0.32F)),
                PartPose.ZERO);
        rightLeg.addOrReplaceChild("r_boot",
                CubeListBuilder.create().texOffs(18, 36).addBox(-2.5F, 8.3F, -2.7F, 5, 4, 5, new CubeDeformation(0.08F)),
                PartPose.ZERO);
        rightLeg.addOrReplaceChild("r_toe",
                CubeListBuilder.create().texOffs(54, 68).addBox(-2.5F, 10.4F, -3.55F, 5, 2, 1, new CubeDeformation(0.08F)),
                PartPose.ZERO);

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(0, 36).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.22F)),
                PartPose.offset(2.25F, 11.5F, 0.0F));
        leftLeg.addOrReplaceChild("l_thigh_pocket",
                CubeListBuilder.create().texOffs(100, 36).addBox(1.95F, 1.4F, -1.5F, 1, 4, 3),
                PartPose.ZERO);
        leftLeg.addOrReplaceChild("l_kneepad",
                CubeListBuilder.create().texOffs(40, 36).addBox(-2.5F, 4.4F, -3.15F, 5, 4, 1, new CubeDeformation(-0.32F)),
                PartPose.ZERO);
        leftLeg.addOrReplaceChild("l_boot",
                CubeListBuilder.create().texOffs(18, 36).addBox(-2.5F, 8.3F, -2.7F, 5, 4, 5, new CubeDeformation(0.08F)),
                PartPose.ZERO);
        leftLeg.addOrReplaceChild("l_toe",
                CubeListBuilder.create().texOffs(54, 68).addBox(-2.5F, 10.4F, -3.55F, 5, 2, 1, new CubeDeformation(0.08F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(GulagBossEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        // Лёгкий угрожающий наклон головы и тяжёлое дыхание грозного палача!
        float breath = Mth.sin(ageInTicks * 0.09F) * 0.035F;
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F) + 0.06F;

        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.15F * limbSwingAmount;
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.15F * limbSwingAmount;

        float swing = this.attackTime;
        float rightPitch = -0.42F + Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 0.65F * limbSwingAmount + breath;
        float leftPitch = -0.10F + Mth.cos(limbSwing * 0.6662F) * 0.85F * limbSwingAmount - breath;

        if (swing > 0.0F) {
            // Тяжёлый рубящий замах пожарным топором сверху вниз с разворотом корпуса!
            float chop = Mth.sin(Mth.sqrt(swing) * (float) Math.PI);
            rightPitch = -2.35F + chop * 2.55F;
            this.body.yRot = -0.32F + chop * 0.64F;
            this.body.xRot = 0.06F + chop * 0.14F;
        } else {
            this.body.yRot = 0.0F;
            this.body.xRot = 0.04F;
        }

        this.rightArm.xRot = rightPitch;
        this.rightArm.zRot = 0.10F + breath;
        this.leftArm.xRot = leftPitch;
        this.leftArm.zRot = -0.10F - breath;
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay,
                               float r, float g, float b, float a) {
        // Высокий, широкоплечий и внушительный палач ГУЛАГа (1.12x)
        ps.pushPose();
        ps.scale(1.12F, 1.12F, 1.12F);
        ps.translate(0.0F, -0.16F, 0.0F);
        this.head.render(ps, vc, light, overlay, r, g, b, a);
        this.body.render(ps, vc, light, overlay, r, g, b, a);
        this.rightArm.render(ps, vc, light, overlay, r, g, b, a);
        this.leftArm.render(ps, vc, light, overlay, r, g, b, a);
        this.rightLeg.render(ps, vc, light, overlay, r, g, b, a);
        this.leftLeg.render(ps, vc, light, overlay, r, g, b, a);
        ps.popPose();
    }
}
