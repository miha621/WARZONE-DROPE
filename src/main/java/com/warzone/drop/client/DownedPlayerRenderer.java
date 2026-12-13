package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.client.syringe.SelfReviveItemRenderer;
import com.warzone.drop.data.WarzonePlayerData;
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
 * Улучшенная низкая поза НОКАУТА (Warzone v2.3.0):
 * - Игрок сидит низко на попе, корпус заметно отклонён назад (-0.52 рад), ноги вытянуты ровно по земле,
 *   силуэт максимально прижат к земле (сложнее попасть за укрытием!).
 * - Во время самореанимации правая рука опускается прямо к правому бедру и вкалывает объёмный 3D-шприц в ногу!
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
        // Максимально низкая посадка на земле (сидит на попе)
        poseStack.translate(0.0D, -0.74D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyRot));
        poseStack.scale(-0.9375F, -0.9375F, 0.9375F);
        poseStack.translate(0.0F, -1.501F, 0.0F);

        model.setupAnim(acp, walkPos, walkSpeed, age, netHeadYaw, headPitch);

        float crawlOsc = Mth.sin(walkPos * 1.4F) * walkSpeed * 0.24F;

        // Ноги лежат почти горизонтально вперёд по земле
        model.rightLeg.xRot = -1.52F + crawlOsc;
        model.leftLeg.xRot = -1.52F - crawlOsc;
        model.rightLeg.yRot = 0.24F;
        model.leftLeg.yRot = -0.24F;
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);

        // Корпус заметно отклонён назад -> общая высота модели ещё ниже!
        model.body.xRot = -0.52F;
        model.body.z = 1.6F;
        model.jacket.copyFrom(model.body);

        // Голова сдвигается вместе с отклонённой спиной и чуть наклонена вперёд, чтобы смотреть ровно
        model.head.z = 3.8F;
        model.head.y = 1.4F;
        model.head.xRot = 0.30F + headPitch * ((float) Math.PI / 180.0F) * 0.45F;
        model.hat.copyFrom(model.head);

        boolean selfReviving = ClientDropState.isPlayerSelfReviving(player.getId());
        float plungeProgress = 0.0F;

        if (selfReviving) {
            // Анимация укола 3D-шприца самореанимации прямо в правую ногу (бедро)!
            float cycle = (player == net.minecraft.client.Minecraft.getInstance().player)
                    ? Mth.clamp((ClientDropState.localReviveTicks + pt) / (float) WarzonePlayerData.SELF_REVIVE_NEEDED_TICKS, 0.0F, 1.0F)
                    : ((age % 80.0F) / 80.0F);
            // 0..0.25: замах и прицеливание к бедру; 0.25..0.42: резкий укол в ногу; 0.42..1.0: нажатие на поршень!
            float jab = cycle < 0.25F ? (cycle / 0.25F) * 0.35F : (cycle < 0.42F ? Mth.lerp((cycle - 0.25F) / 0.17F, 0.35F, 1.0F) : 1.0F);
            plungeProgress = cycle > 0.42F ? Mth.clamp((cycle - 0.42F) / 0.55F, 0.0F, 1.0F) : 0.0F;

            // Правая рука тянется вперёд-вниз к правому бедру
            model.rightArm.z = 2.6F;
            model.rightArm.y = 3.0F;
            model.rightArm.xRot = Mth.lerp(jab, -1.05F, -0.58F);
            model.rightArm.yRot = -0.18F;
            model.rightArm.zRot = -0.16F;

            // Левая рука упирается в землю сзади для равновесия
            model.leftArm.z = 2.6F;
            model.leftArm.y = 3.0F;
            model.leftArm.xRot = 0.42F;
            model.leftArm.zRot = -0.28F;
        } else {
            // Правая рука нацелена вперёд с пистолетом последнего шанса, левая упирается в землю!
            model.rightArm.z = 2.4F;
            model.rightArm.y = 2.8F;
            model.leftArm.z = 2.6F;
            model.leftArm.y = 3.0F;
            model.rightArm.xRot = -1.25F + headPitch * ((float) Math.PI / 180.0F) * 0.65F;
            model.rightArm.yRot = netHeadYaw * ((float) Math.PI / 180.0F) * 0.45F;
            model.rightArm.zRot = 0.04F;
            model.leftArm.xRot = 0.38F + crawlOsc;
            model.leftArm.zRot = -0.32F;
        }
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);

        VertexConsumer vc = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(acp.getSkinTextureLocation()));
        model.renderToBuffer(poseStack, vc, event.getPackedLight(), OverlayTexture.NO_OVERLAY, 1.0F, 0.92F, 0.92F, 1.0F);

        // Отрисовываем сам объёмный 3D-шприц в правой руке, воткнутый прямо в правую ногу!
        if (selfReviving) {
            poseStack.pushPose();
            model.rightArm.translateAndRotate(poseStack);
            poseStack.translate(-0.06F, 0.62F, -0.06F);
            poseStack.mulPose(Axis.XP.rotationDegrees(72.0F));
            poseStack.scale(0.85F, 0.85F, 0.85F);
            SelfReviveItemRenderer.renderSyringeStandalone(
                    poseStack, event.getMultiBufferSource(), event.getPackedLight(),
                    OverlayTexture.NO_OVERLAY, plungeProgress, false);
            poseStack.popPose();
        }

        // Сбрасываем смещения модели для других игроков
        model.body.z = 0.0F;
        model.head.z = 0.0F;
        model.head.y = 0.0F;
        model.rightArm.z = 0.0F;
        model.rightArm.y = 2.0F;
        model.leftArm.z = 0.0F;
        model.leftArm.y = 2.0F;

        poseStack.popPose();
    }
}
