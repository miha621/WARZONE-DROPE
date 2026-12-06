package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.entity.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModSetup {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DROP_PLANE.get(), DropPlaneRenderer::new);
        event.registerEntityRenderer(ModEntities.CUTSCENE_CAMERA.get(), CutsceneCameraRenderer::new);
    }
}
