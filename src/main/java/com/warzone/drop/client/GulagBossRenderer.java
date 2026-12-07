package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.entity.GulagBossEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GulagBossRenderer extends MobRenderer<GulagBossEntity, GulagBossModel> {
    public static final ResourceLocation BOSS_TEX =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/gulag_boss.png");

    public GulagBossRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GulagBossModel(ctx.bakeLayer(ClientModSetup.GULAG_BOSS_LAYER)), 0.65F);
    }

    @Override
    public ResourceLocation getTextureLocation(GulagBossEntity entity) {
        return BOSS_TEX;
    }
}
