package com.corvo.abilities.client;

import com.corvo.abilities.data.CorvoData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Отображает светящуюся Метку Чужого прямо на втором слое скина правой руки (rightSleeve)
 * от третьего лица, в инвентаре и для других игроков на сервере.
 */
public class OutsiderMarkLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final boolean slim;

    public OutsiderMarkLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, boolean slim) {
        super(parent);
        this.slim = slim;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!CorvoData.hasMark(player)) return;
        if (player.isInvisible() || CorvoData.isInvisible(player)) return;
        if (ClientAbilityState.isBlinkShadow(player.getId())) return;
        if (!player.getMainHandItem().isEmpty()) return;

        String morphId = CorvoData.getMorphId(player);
        if (morphId != null && !morphId.isEmpty()) return;

        // Подсветка Метки сильнее у локального игрока во время прицеливания/Переноса
        Minecraft mc = Minecraft.getInstance();
        float energy = 0.0F;
        if (player == mc.player) {
            float blinkP = ClientAbilityState.blinkAnimTicks > 0
                    ? (float) ClientAbilityState.blinkAnimTicks / ClientAbilityState.MAX_BLINK_ANIM_TICKS
                    : 0.0F;
            energy = Math.max(ClientAbilityState.aimProgress * 0.90F, blinkP);
        }

        float pulse = 0.80F + 0.16F * Mth.sin((player.tickCount + partialTick) * 0.14F) + 0.16F * energy;
        pulse = Mth.clamp(pulse, 0.55F, 1.0F);

        float r = Mth.lerp(energy, 1.00F, 0.30F);
        float g = Mth.lerp(energy, 0.86F, 0.95F);
        float b = Mth.lerp(energy, 0.52F, 1.00F);
        float a = Mth.clamp(0.92F * pulse, 0.0F, 1.0F);

        poseStack.pushPose();
        // Привязываем к второму слою правой руки (rightSleeve)
        this.getParentModel().rightSleeve.translateAndRotate(poseStack);

        // Внешняя грань второго слоя скина (с учётом CubeDeformation 0.25F и типа модели Steve/Alex)
        boolean hasOuterSleeve = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
        float x;
        if (this.slim) {
            x = hasOuterSleeve ? -0.1445F : -0.1285F;
        } else {
            x = hasOuterSleeve ? -0.2070F : -0.1910F;
        }
        float cy = 0.455F; // Тыльная сторона кисти
        float cz = 0.0F;
        float s = 0.112F;

        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        Matrix3f norm = pose.normal();

        RenderType renderType = RenderType.entityTranslucent(OutsiderMarkTexture.getLocation());
        VertexConsumer vc = bufferSource.getBuffer(renderType);

        // Рисуем светящуюся Метку поверх второго слоя скина (полная яркость FULL_BRIGHT)
        vc.vertex(mat, x, cy - s, cz - s).color(r, g, b, a).uv(0.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, -1.0F, 0.0F, 0.0F).endVertex();
        vc.vertex(mat, x, cy + s, cz - s).color(r, g, b, a).uv(0.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, -1.0F, 0.0F, 0.0F).endVertex();
        vc.vertex(mat, x, cy + s, cz + s).color(r, g, b, a).uv(1.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, -1.0F, 0.0F, 0.0F).endVertex();
        vc.vertex(mat, x, cy - s, cz + s).color(r, g, b, a).uv(1.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, -1.0F, 0.0F, 0.0F).endVertex();

        poseStack.popPose();
    }
}
