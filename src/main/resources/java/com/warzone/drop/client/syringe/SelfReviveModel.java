package com.warzone.drop.client.syringe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;

/**
 * Ультра-детализированная 3D-модель боевого Шприца самореанимации (Warzone Stim):
 * - Хирургическая стальная игла со скошенным остриём и резьбовым шестигранным фиксатором.
 * - Кристально-прозрачная градуированная колба (256x256 HD текстура с рисками дозировки).
 * - Светящийся изумрудный стимулятор внутри колбы (FULL_BRIGHT) с плавным опустошением.
 * - Две титановые защитные боковые дуги каркаса, медицинское красно-белое кольцо с крестом,
 *   рифлёные эргономичные крылья для пальцев и подвижный поршень с красной кнопкой упора.
 */
public class SelfReviveModel extends Model {
    private final ModelPart solidGroup;
    private final ModelPart liquidGroup;
    private final ModelPart glassGroup;
    private final ModelPart plungerPart;

    public SelfReviveModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.solidGroup = root.getChild("solid");
        this.liquidGroup = root.getChild("liquid");
        this.glassGroup = root.getChild("glass");
        this.plungerPart = root.getChild("plunger");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition solid = root.addOrReplaceChild("solid", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition liquid = root.addOrReplaceChild("liquid", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition glass = root.addOrReplaceChild("glass", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition plunger = root.addOrReplaceChild("plunger", CubeListBuilder.create(), PartPose.ZERO);

        // --- 1. СТАЛЬНАЯ ИГЛА И РЕЗЬБОВОЙ КОНУС (вниз по +Y для укола в ногу) ---
        solid.addOrReplaceChild("needle_shaft",
                CubeListBuilder.create().texOffs(0, 0).addBox(-0.18F, 4.6F, -0.18F, 0.36F, 4.2F, 0.36F),
                PartPose.ZERO);
        solid.addOrReplaceChild("needle_bevel_tip",
                CubeListBuilder.create().texOffs(4, 0).addBox(-0.11F, 8.7F, -0.11F, 0.22F, 1.1F, 0.22F),
                PartPose.ZERO);
        solid.addOrReplaceChild("needle_luer_cone",
                CubeListBuilder.create().texOffs(0, 12).addBox(-0.56F, 3.4F, -0.56F, 1.12F, 1.35F, 1.12F),
                PartPose.ZERO);
        solid.addOrReplaceChild("needle_hex_nut",
                CubeListBuilder.create().texOffs(64, 0).addBox(-0.92F, 2.55F, -0.92F, 1.84F, 0.95F, 1.84F),
                PartPose.ZERO);

        // --- 2. ЗАЩИТНЫЙ ТИТАНОВЫЙ КАРКАС КОЛБЫ И МЕДИЦИНСКОЕ КОЛЬЦО ---
        solid.addOrReplaceChild("barrel_cap_bottom",
                CubeListBuilder.create().texOffs(64, 14).addBox(-1.42F, 1.80F, -1.42F, 2.84F, 0.85F, 2.84F),
                PartPose.ZERO);
        // Красно-белый медицинский пояс с крестом (зона u=64, v=64..86 в логических 128x128)
        solid.addOrReplaceChild("medical_cross_band",
                CubeListBuilder.create().texOffs(64, 64).addBox(-1.48F, 0.72F, -1.48F, 2.96F, 1.12F, 2.96F),
                PartPose.ZERO);
        // Две прочные титановые боковые дуги-рейки, защищающие стеклянную колбу
        solid.addOrReplaceChild("guard_rail_left",
                CubeListBuilder.create().texOffs(0, 24).addBox(-1.66F, -4.15F, -0.32F, 0.34F, 6.25F, 0.64F),
                PartPose.ZERO);
        solid.addOrReplaceChild("guard_rail_right",
                CubeListBuilder.create().texOffs(0, 24).addBox(1.32F, -4.15F, -0.32F, 0.34F, 6.25F, 0.64F),
                PartPose.ZERO);
        // Верхний полимерный фиксатор и эргономичные рифлёные крылья упора для пальцев
        solid.addOrReplaceChild("barrel_cap_top",
                CubeListBuilder.create().texOffs(64, 28).addBox(-1.54F, -4.50F, -1.54F, 3.08F, 0.92F, 3.08F),
                PartPose.ZERO);
        solid.addOrReplaceChild("finger_wing_left",
                CubeListBuilder.create().texOffs(64, 42).addBox(-3.25F, -4.45F, -1.15F, 1.80F, 0.72F, 2.30F),
                PartPose.ZERO);
        solid.addOrReplaceChild("finger_wing_right",
                CubeListBuilder.create().texOffs(64, 42).addBox(1.45F, -4.45F, -1.15F, 1.80F, 0.72F, 2.30F),
                PartPose.ZERO);

        // --- 3. ГРАДУИРОВАННАЯ СТЕКЛЯННАЯ КОЛБА ---
        glass.addOrReplaceChild("glass_barrel",
                CubeListBuilder.create().texOffs(0, 64).addBox(-1.32F, -3.72F, -1.32F, 2.64F, 5.58F, 2.64F),
                PartPose.ZERO);

        // --- 4. СВЕТЯЩИЙСЯ ИЗУМРУДНЫЙ АДРЕНАЛИНОВЫЙ СТИМУЛЯТОР (FULL_BRIGHT) ---
        liquid.addOrReplaceChild("stim_liquid",
                CubeListBuilder.create().texOffs(64, 90).addBox(-1.04F, -3.05F, -1.04F, 2.08F, 4.78F, 2.08F),
                PartPose.ZERO);

        // --- 5. ПОДВИЖНЫЙ ПОРШЕНЬ СО ШТОКОМ, ПРУЖИНОЙ И КРАСНОЙ КНОПКОЙ АКТИВАЦИИ ---
        plunger.addOrReplaceChild("plunger_stopper_1",
                CubeListBuilder.create().texOffs(64, 14).addBox(-1.08F, -3.62F, -1.08F, 2.16F, 0.55F, 2.16F),
                PartPose.ZERO);
        plunger.addOrReplaceChild("plunger_stopper_2",
                CubeListBuilder.create().texOffs(64, 28).addBox(-1.02F, -3.02F, -1.02F, 2.04F, 0.35F, 2.04F),
                PartPose.ZERO);
        plunger.addOrReplaceChild("plunger_rod_x",
                CubeListBuilder.create().texOffs(0, 12).addBox(-0.46F, -8.35F, -0.18F, 0.92F, 4.85F, 0.36F),
                PartPose.ZERO);
        plunger.addOrReplaceChild("plunger_rod_z",
                CubeListBuilder.create().texOffs(0, 12).addBox(-0.18F, -8.35F, -0.46F, 0.36F, 4.85F, 0.92F),
                PartPose.ZERO);
        plunger.addOrReplaceChild("plunger_thumb_base",
                CubeListBuilder.create().texOffs(64, 0).addBox(-1.68F, -9.05F, -1.68F, 3.36F, 0.72F, 3.36F),
                PartPose.ZERO);
        plunger.addOrReplaceChild("plunger_red_button",
                CubeListBuilder.create().texOffs(64, 64).addBox(-1.12F, -9.35F, -1.12F, 2.24F, 0.36F, 2.24F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void renderSyringe(PoseStack poseStack, VertexConsumer solidVc, VertexConsumer glassVc,
                              int light, int fullBright, int overlay, float plungeFraction) {
        this.solidGroup.render(poseStack, solidVc, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);

        poseStack.pushPose();
        poseStack.translate(0.0F, plungeFraction * 0.26F, 0.0F);
        this.plungerPart.render(poseStack, solidVc, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        float remain = Math.max(0.08F, 1.0F - plungeFraction * 0.88F);
        poseStack.pushPose();
        poseStack.translate(0.0F, (1.0F - remain) * 0.13F, 0.0F);
        poseStack.scale(1.0F, remain, 1.0F);
        this.liquidGroup.render(poseStack, solidVc, fullBright, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        this.glassGroup.render(poseStack, glassVc, light, overlay, 1.0F, 1.0F, 1.0F, 0.70F);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vc, int light, int overlay,
                               float r, float g, float b, float a) {
        this.solidGroup.render(poseStack, vc, light, overlay, r, g, b, a);
    }
}
