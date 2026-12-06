package com.warzone.drop.client.syringe;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.client.ClientModSetup;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class SelfReviveItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ResourceLocation SYRINGE_TEX =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/item/self_revive_3d.png");

    private static SelfReviveModel sharedModel;

    public SelfReviveItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    public static SelfReviveModel getModel() {
        if (sharedModel == null) {
            sharedModel = new SelfReviveModel(
                    Minecraft.getInstance().getEntityModels().bakeLayer(ClientModSetup.SELF_REVIVE_LAYER)
            );
        }
        return sharedModel;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext,
                             PoseStack poseStack, MultiBufferSource buffer,
                             int packedLight, int packedOverlay) {
        renderSyringeStandalone(poseStack, buffer, packedLight, packedOverlay, 0.0F, true);
    }

    public static void renderSyringeStandalone(PoseStack poseStack, MultiBufferSource buffer,
                                               int packedLight, int packedOverlay,
                                               float plungeFraction, boolean centerForItem) {
        SelfReviveModel model = getModel();
        poseStack.pushPose();
        if (centerForItem) {
            poseStack.translate(0.5D, 0.45D, 0.5D);
            poseStack.scale(0.85F, -0.85F, -0.85F);
        }
        VertexConsumer solidVc = buffer.getBuffer(RenderType.entityCutoutNoCull(SYRINGE_TEX));
        VertexConsumer glassVc = buffer.getBuffer(RenderType.entityTranslucent(SYRINGE_TEX));
        model.renderSyringe(poseStack, solidVc, glassVc, packedLight, LightTexture.FULL_BRIGHT, packedOverlay, plungeFraction);
        poseStack.popPose();
    }
}
