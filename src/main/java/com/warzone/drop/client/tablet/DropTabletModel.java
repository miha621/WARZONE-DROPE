package com.warzone.drop.client.tablet;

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
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Объёмная 3D-модель защищённого военного Тактического планшета высадки (Warzone):
 * - Бронированный корпус с 4 прорезиненными угловыми бамперами, боковыми рукоятками,
 *   задним аккумуляторным отсеком, складной антенной связи и физическими кнопками.
 * - Динамический передний экран с 3 состояниями: ВЫКЛ (тёмное стекло) -> ЗАГРУЗКА (Warzone OS) ->
 *   АКТИВНОЕ СВЕТЯЩЕЕСЯ МЕНЮ с живой радарной полосой сканирования (FULL_BRIGHT)!
 */
public class DropTabletModel extends Model {
    public static final int SCREEN_OFF = 0;
    public static final int SCREEN_BOOT = 1;
    public static final int SCREEN_MENU = 2;

    private final ModelPart chassisGroup;
    private final ModelPart ledRed;
    private final ModelPart ledAmber;
    private final ModelPart ledGreen;

    public DropTabletModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.chassisGroup = root.getChild("chassis");
        this.ledRed = root.getChild("led_red");
        this.ledAmber = root.getChild("led_amber");
        this.ledGreen = root.getChild("led_green");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition chassis = root.addOrReplaceChild("chassis", CubeListBuilder.create(), PartPose.ZERO);

        // 1. Основная бронированная пластина корпуса планшета (ширина 13.6, высота 9.4, толщина 1.1)
        chassis.addOrReplaceChild("main_body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-6.8F, -4.7F, -0.35F, 13.6F, 9.4F, 1.10F),
                PartPose.ZERO);

        // 2. Углублённая защитная рамка вокруг дисплея (создаёт реальную 3D-глубину экрана!)
        chassis.addOrReplaceChild("bezel_top",
                CubeListBuilder.create().texOffs(0, 0).addBox(-6.6F, -4.7F, -0.72F, 13.2F, 0.85F, 0.42F),
                PartPose.ZERO);
        chassis.addOrReplaceChild("bezel_bottom",
                CubeListBuilder.create().texOffs(0, 0).addBox(-6.6F, 3.85F, -0.72F, 13.2F, 0.85F, 0.42F),
                PartPose.ZERO);
        chassis.addOrReplaceChild("bezel_left",
                CubeListBuilder.create().texOffs(0, 0).addBox(-6.8F, -3.9F, -0.72F, 0.90F, 7.8F, 0.42F),
                PartPose.ZERO);
        chassis.addOrReplaceChild("bezel_right",
                CubeListBuilder.create().texOffs(0, 0).addBox(5.90F, -3.9F, -0.72F, 0.90F, 7.8F, 0.42F),
                PartPose.ZERO);

        // 3. 4 усиленных прорезиненных угловых бампера (как у военных защищённых планшетов!)
        chassis.addOrReplaceChild("bumper_tl",
                CubeListBuilder.create().texOffs(32, 0).addBox(-7.25F, -5.15F, -0.82F, 1.85F, 1.85F, 1.72F),
                PartPose.ZERO);
        chassis.addOrReplaceChild("bumper_tr",
                CubeListBuilder.create().texOffs(32, 0).addBox(5.40F, -5.15F, -0.82F, 1.85F, 1.85F, 1.72F),
                PartPose.ZERO);
        chassis.addOrReplaceChild("bumper_bl",
                CubeListBuilder.create().texOffs(32, 0).addBox(-7.25F, 3.30F, -0.82F, 1.85F, 1.85F, 1.72F),
                PartPose.ZERO);
        chassis.addOrReplaceChild("bumper_br",
                CubeListBuilder.create().texOffs(32, 0).addBox(5.40F, 3.30F, -0.82F, 1.85F, 1.85F, 1.72F),
                PartPose.ZERO);

        // 4. Прорезиненные боковые рукоятки-накладки для удобного хвата
        chassis.addOrReplaceChild("grip_left",
                CubeListBuilder.create().texOffs(32, 10).addBox(-7.35F, -2.5F, -0.55F, 0.65F, 5.0F, 1.35F),
                PartPose.ZERO);
        chassis.addOrReplaceChild("grip_right",
                CubeListBuilder.create().texOffs(32, 10).addBox(6.70F, -2.5F, -0.55F, 0.65F, 5.0F, 1.35F),
                PartPose.ZERO);

        // 5. Задний аккумуляторный модуль и складная опора
        chassis.addOrReplaceChild("rear_battery",
                CubeListBuilder.create().texOffs(0, 32).addBox(-4.6F, -3.1F, 0.72F, 9.2F, 6.2F, 0.55F),
                PartPose.ZERO);
        chassis.addOrReplaceChild("rear_latch",
                CubeListBuilder.create().texOffs(32, 0).addBox(-1.4F, 1.8F, 1.22F, 2.8F, 1.1F, 0.25F),
                PartPose.ZERO);

        // 6. Тактическая антенна связи сверху справа + модуль спутникового приёмника GPS
        chassis.addOrReplaceChild("gps_module",
                CubeListBuilder.create().texOffs(32, 0).addBox(2.2F, -5.55F, -0.35F, 2.8F, 0.85F, 1.10F),
                PartPose.ZERO);
        chassis.addOrReplaceChild("antenna_mast",
                CubeListBuilder.create().texOffs(0, 32).addBox(4.05F, -9.2F, -0.05F, 0.45F, 3.85F, 0.45F),
                PartPose.ZERO);
        chassis.addOrReplaceChild("antenna_tip",
                CubeListBuilder.create().texOffs(48, 48).addBox(3.98F, -9.75F, -0.12F, 0.60F, 0.65F, 0.60F),
                PartPose.ZERO);

        // 7. Физические тактические кнопки на нижней рамке (под экраном)
        chassis.addOrReplaceChild("btn_1",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.8F, 4.02F, -0.86F, 1.4F, 0.46F, 0.22F),
                PartPose.ZERO);
        chassis.addOrReplaceChild("btn_2",
                CubeListBuilder.create().texOffs(0, 32).addBox(-0.7F, 4.02F, -0.86F, 1.4F, 0.46F, 0.22F),
                PartPose.ZERO);
        chassis.addOrReplaceChild("btn_3",
                CubeListBuilder.create().texOffs(0, 32).addBox(1.4F, 4.02F, -0.86F, 1.4F, 0.46F, 0.22F),
                PartPose.ZERO);

        // 8. Индикатор питания LED на верхней рамке (Красный / Янтарный / Зелёный)
        root.addOrReplaceChild("led_red",
                CubeListBuilder.create().texOffs(34, 34).addBox(-4.8F, -4.45F, -0.84F, 0.85F, 0.36F, 0.20F),
                PartPose.ZERO);
        root.addOrReplaceChild("led_amber",
                CubeListBuilder.create().texOffs(50, 34).addBox(-4.8F, -4.45F, -0.84F, 0.85F, 0.36F, 0.20F),
                PartPose.ZERO);
        root.addOrReplaceChild("led_green",
                CubeListBuilder.create().texOffs(34, 50).addBox(-4.8F, -4.45F, -0.84F, 0.85F, 0.36F, 0.20F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void renderTablet(PoseStack poseStack, VertexConsumer solidVc, VertexConsumer glowVc,
                             int light, int fullBright, int overlay,
                             int screenMode, float screenBrightness, float animTime) {
        this.chassisGroup.render(poseStack, solidVc, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);

        // Светящийся индикатор питания на верхней рамке
        if (screenMode == SCREEN_OFF) {
            this.ledRed.render(poseStack, solidVc, fullBright, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        } else if (screenMode == SCREEN_BOOT) {
            this.ledAmber.render(poseStack, solidVc, fullBright, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            this.ledGreen.render(poseStack, solidVc, fullBright, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        }

        // Пиксельно-точный 3D экран планшета внутри рамки (в единицах модели 1/16 блока)
        // Передняя грань расположена на z = -0.44 / 16.0F (внутри углубления рамки z = -0.72..-0.35!)
        float x0 = -5.92F / 16.0F;
        float x1 =  5.92F / 16.0F;
        float y0 = -3.88F / 16.0F;
        float y1 =  3.88F / 16.0F;
        float zScreen = -0.46F / 16.0F;

        float u0, v0, u1, v1;
        int screenLight;
        float br = Mth.clamp(screenBrightness, 0.15F, 1.0F);

        if (screenMode == SCREEN_OFF) {
            // Верхне-правый квадрант: выключенное тёмное стекло
            u0 = 0.504F; v0 = 0.004F; u1 = 0.996F; v1 = 0.496F;
            screenLight = light;
            br = 1.0F;
        } else if (screenMode == SCREEN_BOOT) {
            // Нижне-левый квадрант: экран загрузки Warzone OS!
            u0 = 0.004F; v0 = 0.504F; u1 = 0.496F; v1 = 0.996F;
            screenLight = fullBright;
        } else {
            // Нижне-правый квадрант: включённое светящееся меню высадки с детальной картой!
            u0 = 0.504F; v0 = 0.504F; u1 = 0.996F; v1 = 0.996F;
            screenLight = fullBright;
        }

        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();

        int cVal = (int) (br * 255.0F);
        solidVc.vertex(m, x0, y1, zScreen).color(cVal, cVal, cVal, 255).uv(u0, v1).overlayCoords(overlay).uv2(screenLight).normal(n, 0.0F, 0.0F, -1.0F).endVertex();
        solidVc.vertex(m, x1, y1, zScreen).color(cVal, cVal, cVal, 255).uv(u1, v1).overlayCoords(overlay).uv2(screenLight).normal(n, 0.0F, 0.0F, -1.0F).endVertex();
        solidVc.vertex(m, x1, y0, zScreen).color(cVal, cVal, cVal, 255).uv(u1, v0).overlayCoords(overlay).uv2(screenLight).normal(n, 0.0F, 0.0F, -1.0F).endVertex();
        solidVc.vertex(m, x0, y0, zScreen).color(cVal, cVal, cVal, 255).uv(u0, v0).overlayCoords(overlay).uv2(screenLight).normal(n, 0.0F, 0.0F, -1.0F).endVertex();

        // Живая бегущая зелёная полоска радарного сканирования по включённому экрану!
        if (screenMode != SCREEN_OFF && glowVc != null) {
            float scanProg = (animTime * 0.032F) % 1.0F;
            float sy0 = Mth.lerp(scanProg, y0 + 0.02F, y1 - 0.05F);
            float sy1 = sy0 + 0.024F;
            float zScan = zScreen - 0.004F;
            int alpha = (int) (72.0F * br);
            glowVc.vertex(m, x0 + 0.01F, sy1, zScan).color(90, 255, 145, alpha).uv(0.30F, 0.42F).overlayCoords(overlay).uv2(fullBright).normal(n, 0.0F, 0.0F, -1.0F).endVertex();
            glowVc.vertex(m, x1 - 0.01F, sy1, zScan).color(90, 255, 145, alpha).uv(0.34F, 0.42F).overlayCoords(overlay).uv2(fullBright).normal(n, 0.0F, 0.0F, -1.0F).endVertex();
            glowVc.vertex(m, x1 - 0.01F, sy0, zScan).color(90, 255, 145, alpha).uv(0.34F, 0.40F).overlayCoords(overlay).uv2(fullBright).normal(n, 0.0F, 0.0F, -1.0F).endVertex();
            glowVc.vertex(m, x0 + 0.01F, sy0, zScan).color(90, 255, 145, alpha).uv(0.30F, 0.40F).overlayCoords(overlay).uv2(fullBright).normal(n, 0.0F, 0.0F, -1.0F).endVertex();
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vc, int light, int overlay,
                               float r, float g, float b, float a) {
        this.chassisGroup.render(poseStack, vc, light, overlay, r, g, b, a);
    }
}
