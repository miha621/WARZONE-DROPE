package com.warzone.drop.client.tablet;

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

public class DropTabletItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ResourceLocation TABLET_TEX =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/item/drop_tablet_3d.png");

    private static DropTabletModel sharedModel;

    public DropTabletItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    public static DropTabletModel getModel() {
        if (sharedModel == null) {
            sharedModel = new DropTabletModel(
                    Minecraft.getInstance().getEntityModels().bakeLayer(ClientModSetup.DROP_TABLET_LAYER)
            );
        }
        return sharedModel;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext,
                             PoseStack poseStack, MultiBufferSource buffer,
                             int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();
        float animTime = mc.player != null ? (mc.player.tickCount + mc.getFrameTime()) : 0.0F;
        // В GUI, на земле и от 3-го лица планшет сразу показывает включённое красивое 3D-меню
        // (в 1-м лице анимацию включения экрана управляет DropTabletAnimHandler!)
        int mode = DropTabletModel.SCREEN_MENU;
        float brightness = 1.0F;
        if (displayContext == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                || displayContext == ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
            mode = DropTabletAnimHandler.getCurrentScreenMode();
            brightness = DropTabletAnimHandler.getCurrentScreenBrightness();
        }
        renderTabletStandalone(poseStack, buffer, packedLight, packedOverlay, mode, brightness, animTime, true);
    }

    public static void renderTabletStandalone(PoseStack poseStack, MultiBufferSource buffer,
                                              int packedLight, int packedOverlay,
                                              int screenMode, float screenBrightness,
                                              float animTime, boolean centerForItem) {
        DropTabletModel model = getModel();
        poseStack.pushPose();
        if (centerForItem) {
            poseStack.translate(0.5D, 0.50D, 0.5D);
            poseStack.scale(1.0F, -1.0F, -1.0F);
        }
        VertexConsumer solidVc = buffer.getBuffer(RenderType.entityCutoutNoCull(TABLET_TEX));
        VertexConsumer glowVc = buffer.getBuffer(RenderType.entityTranslucent(TABLET_TEX));
        model.renderTablet(poseStack, solidVc, glowVc, packedLight, LightTexture.FULL_BRIGHT, packedOverlay,
                screenMode, screenBrightness, animTime);
        poseStack.popPose();
    }
}
