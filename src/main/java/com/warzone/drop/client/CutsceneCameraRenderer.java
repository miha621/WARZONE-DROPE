package com.warzone.drop.client;

import com.warzone.drop.entity.CutsceneCameraEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class CutsceneCameraRenderer extends EntityRenderer<CutsceneCameraEntity> {
    public CutsceneCameraRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(CutsceneCameraEntity entity) {
        return new ResourceLocation("minecraft", "textures/misc/white.png");
    }
}
