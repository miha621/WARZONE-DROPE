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
 * Объёмная 3D-модель медицинского шприца самореанимации (Warzone):
 * стальная игла, конусная насадка, стеклянный цилиндр со светящимся зелёным стимулятором,
 * крылья упора для пальцев, подвижный поршень и кнопка-упор.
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

        // Игла (смотрит вниз по +Y — удобно для укола в ногу!)
        solid.addOrReplaceChild("needle_tip",
                CubeListBuilder.create().texOffs(0, 0).addBox(-0.22F, 4.4F, -0.22F, 0.44F, 4.2F, 0.44F),
                PartPose.ZERO);
        // Конус крепления иглы
        solid.addOrReplaceChild("needle_hub",
                CubeListBuilder.create().texOffs(64, 0).addBox(-0.75F, 2.8F, -0.75F, 1.50F, 1.7F, 1.50F),
                PartPose.ZERO);
        // Нижнее металлическое кольцо цилиндра + красная медицинская полоса
        solid.addOrReplaceChild("barrel_cap_bottom",
                CubeListBuilder.create().texOffs(64, 16).addBox(-1.35F, 1.9F, -1.35F, 2.70F, 1.0F, 2.70F),
                PartPose.ZERO);
        solid.addOrReplaceChild("medical_red_ring",
                CubeListBuilder.create().texOffs(64, 64).addBox(-1.42F, 1.15F, -1.42F, 2.84F, 0.78F, 2.84F),
                PartPose.ZERO);
        // Верхний полимерный фланец + крылья упора для пальцев
        solid.addOrReplaceChild("finger_flange",
                CubeListBuilder.create().texOffs(64, 30).addBox(-2.85F, -4.4F, -1.35F, 5.70F, 0.85F, 2.70F),
                PartPose.ZERO);

        // Полупрозрачный стеклянный цилиндр
        glass.addOrReplaceChild("glass_barrel",
                CubeListBuilder.create().texOffs(0, 64).addBox(-1.30F, -3.65F, -1.30F, 2.60F, 5.65F, 2.60F),
                PartPose.ZERO);

        // Светящийся изумрудно-зелёный медицинский стимулятор внутри колбы (FULL_BRIGHT!)
        liquid.addOrReplaceChild("stim_liquid",
                CubeListBuilder.create().texOffs(64, 82).addBox(-1.02F, -2.95F, -1.02F, 2.04F, 4.70F, 2.04F),
                PartPose.ZERO);

        // Подвижный поршень со штоком и кнопкой большого пальца (вдвигается вниз при уколе!)
        plunger.addOrReplaceChild("plunger_stopper",
                CubeListBuilder.create().texOffs(64, 44).addBox(-1.06F, -3.55F, -1.06F, 2.12F, 0.75F, 2.12F),
                PartPose.ZERO);
        plunger.addOrReplaceChild("plunger_rod",
                CubeListBuilder.create().texOffs(0, 16).addBox(-0.42F, -7.8F, -0.42F, 0.84F, 4.4F, 0.84F),
                PartPose.ZERO);
        plunger.addOrReplaceChild("plunger_thumb_pad",
                CubeListBuilder.create().texOffs(64, 0).addBox(-1.55F, -8.5F, -1.55F, 3.10F, 0.75F, 3.10F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void renderSyringe(PoseStack poseStack, VertexConsumer solidVc, VertexConsumer glassVc,
                              int light, int fullBright, int overlay, float plungeFraction) {
        this.solidGroup.render(poseStack, solidVc, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);

        // Поршень плавно опускается вниз (по +Y) во время инъекции!
        poseStack.pushPose();
        poseStack.translate(0.0F, plungeFraction * 0.24F, 0.0F);
        this.plungerPart.render(poseStack, solidVc, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // Светящаяся зелёная жидкость стимулятора уменьшается по мере введения
        float remain = Math.max(0.08F, 1.0F - plungeFraction * 0.88F);
        poseStack.pushPose();
        poseStack.translate(0.0F, (1.0F - remain) * 0.12F, 0.0F);
        poseStack.scale(1.0F, remain, 1.0F);
        this.liquidGroup.render(poseStack, solidVc, fullBright, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // Стеклянная колба поверх жидкости
        this.glassGroup.render(poseStack, glassVc, light, overlay, 1.0F, 1.0F, 1.0F, 0.72F);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vc, int light, int overlay,
                               float r, float g, float b, float a) {
        this.solidGroup.render(poseStack, vc, light, overlay, r, g, b, a);
    }
}
