package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Отрисовывает игрока в состоянии НОКАУТА (Downed):
 * персонаж сидит на земле (на пятой точке), ноги вытянуты вперёд и перебирают при отползании,
 * корпус слегка отклонён назад, а во время самореанимации правая рука прижимает шприц к груди!
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class DownedPlayerRenderer {

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!ClientDropState.isPlayerDowned(player.getId())) return;
        if (!(player instanceof AbstractClientPlayer acp)) return;

        event.setCanceled(true);

        float pt = event.getPartialTick();
        PoseStack poseStack = event.getPoseStack();
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();

        model.setAllVisible(true);
        model.crouching = false;
        model.riding = false;
        model.young = false;

        float bodyRot = Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot);
        float headRot = Mth.rotLerp(pt, player.yHeadRotO, player.yHeadRot);
        float netHeadYaw = Mth.wrapDegrees(headRot - bodyRot);
        float headPitch = Mth.lerp(pt, player.xRotO, player.getXRot());
        float age = player.tickCount + pt;
        float walkSpeed = Math.min(1.0F, player.walkAnimation.speed(pt));
        float walkPos = player.walkAnimation.position(pt);

        poseStack.pushPose();
        // Опускаем модель вниз на землю (сидя на жопе)
        poseStack.translate(0.0D, -0.58D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyRot));
        poseStack.scale(-0.9375F, -0.9375F, 0.9375F);
        poseStack.translate(0.0F, -1.501F, 0.0F);

        model.setupAnim(acp, walkPos, walkSpeed, age, netHeadYaw, headPitch);

        // Поза сидя-ползком (Warzone Downed):
        float crawlOsc = Mth.sin(walkPos * 1.4F) * walkSpeed * 0.28F;
        // Ноги вытянуты вперёд и чуть врозь (сидит на земле)
        model.rightLeg.xRot = -1.42F + crawlOsc;
        model.leftLeg.xRot = -1.42F - crawlOsc;
        model.rightLeg.yRot = 0.22F;
        model.leftLeg.yRot = -0.22F;
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);

        // Корпус слегка откинут назад
        model.body.xRot = -0.20F;
        model.jacket.copyFrom(model.body);

        if (ClientDropState.isPlayerReviving(player.getId())) {
            // Самореанимация: правая рука вкалывает шприц в грудь!
            float pulse = Mth.sin(age * 0.45F) * 0.08F;
            model.rightArm.xRot = -1.25F + pulse;
            model.rightArm.yRot = 0.55F;
            model.leftArm.xRot = -0.65F;
            model.leftArm.yRot = -0.35F;
        } else {
            // Отползание: руки упираются в землю / придерживают рану
            model.rightArm.xRot = -0.55F - crawlOsc;
            model.leftArm.xRot = -0.55F + crawlOsc;
            model.rightArm.zRot = 0.25F;
            model.leftArm.zRot = -0.25F;
        }
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);

        VertexConsumer vc = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(acp.getSkinTextureLocation()));
        model.renderToBuffer(poseStack, vc, event.getPackedLight(), OverlayTexture.NO_OVERLAY, 1.0F, 0.90F, 0.90F, 1.0F);

        poseStack.popPose();
    }
}
