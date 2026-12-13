package com.warzone.drop.client.watch;

import com.warzone.drop.client.ClientModSetup;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

public class WristwatchLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final WristwatchModel model;

    public WristwatchLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                           EntityModelSet modelSet) {
        super(parent);
        this.model = new WristwatchModel(modelSet.bakeLayer(ClientModSetup.WRISTWATCH_LAYER));
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || player.isSpectator()) return;

        boolean slim = "slim".equals(player.getModelName());
        ps.pushPose();
        this.getParentModel().leftArm.translateAndRotate(ps);
        ps.translate(slim ? 0.03125F : 0.0625F, 0.44F, 0.0F);
        this.model.renderOnWristThirdPerson(ps, buffer, packedLight);
        ps.popPose();
    }
}
