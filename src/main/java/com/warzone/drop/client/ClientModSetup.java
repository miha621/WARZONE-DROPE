package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.client.armor.GhostArmorModel;
import com.warzone.drop.client.armor.NiktoArmorModel;
import com.warzone.drop.client.armor.ZikArmorModel;
import com.warzone.drop.client.syringe.SelfReviveModel;
import com.warzone.drop.client.tablet.DropTabletModel;
import com.warzone.drop.client.watch.WristwatchLayer;
import com.warzone.drop.client.watch.WristwatchModel;
import com.warzone.drop.entity.ModEntities;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModSetup {
    public static final ModelLayerLocation GAS_MASK_LAYER = new ModelLayerLocation(
            new ResourceLocation(WarzoneDropMod.MOD_ID, "gas_mask"), "main");
    public static final ModelLayerLocation SELF_REVIVE_LAYER = new ModelLayerLocation(
            new ResourceLocation(WarzoneDropMod.MOD_ID, "self_revive_syringe"), "main");
    public static final ModelLayerLocation DROP_TABLET_LAYER = new ModelLayerLocation(
            new ResourceLocation(WarzoneDropMod.MOD_ID, "drop_tablet_3d"), "main");
    public static final ModelLayerLocation GULAG_BOSS_LAYER = new ModelLayerLocation(
            new ResourceLocation(WarzoneDropMod.MOD_ID, "gulag_boss"), "main");
    public static final ModelLayerLocation NIKTO_ARMOR_LAYER = new ModelLayerLocation(
            new ResourceLocation(WarzoneDropMod.MOD_ID, "nikto_armor"), "main");
    public static final ModelLayerLocation GHOST_ARMOR_LAYER = new ModelLayerLocation(
            new ResourceLocation(WarzoneDropMod.MOD_ID, "ghost_armor"), "main");
    public static final ModelLayerLocation ZIK_ARMOR_LAYER = new ModelLayerLocation(
            new ResourceLocation(WarzoneDropMod.MOD_ID, "zik_armor"), "main");
    public static final ModelLayerLocation WRISTWATCH_LAYER = new ModelLayerLocation(
            new ResourceLocation(WarzoneDropMod.MOD_ID, "tactical_watch"), "main");

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DROP_PLANE.get(), DropPlaneRenderer::new);
        event.registerEntityRenderer(ModEntities.GAS_MISSILE.get(), GasMissileRenderer::new);
        event.registerEntityRenderer(ModEntities.EXTRACTION_HELI.get(), ExtractionHeliRenderer::new);
        event.registerEntityRenderer(ModEntities.LOADOUT_CRATE.get(), LoadoutCrateRenderer::new);
        event.registerEntityRenderer(ModEntities.GULAG_BOSS.get(), GulagBossRenderer::new);
        event.registerEntityRenderer(ModEntities.CUTSCENE_CAMERA.get(), CutsceneCameraRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GAS_MASK_LAYER, GasMaskModel::createLayer);
        event.registerLayerDefinition(SELF_REVIVE_LAYER, SelfReviveModel::createLayer);
        event.registerLayerDefinition(DROP_TABLET_LAYER, DropTabletModel::createLayer);
        event.registerLayerDefinition(GULAG_BOSS_LAYER, GulagBossModel::createLayer);
        event.registerLayerDefinition(NIKTO_ARMOR_LAYER, NiktoArmorModel::createLayer);
        event.registerLayerDefinition(GHOST_ARMOR_LAYER, GhostArmorModel::createLayer);
        event.registerLayerDefinition(ZIK_ARMOR_LAYER, ZikArmorModel::createLayer);
        event.registerLayerDefinition(WRISTWATCH_LAYER, WristwatchModel::createLayer);
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer pr) {
                pr.addLayer(new WristwatchLayer(pr, event.getEntityModels()));
            }
        }
    }
}
