package com.corvo.abilities.client.mask;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.corvo.abilities.client.OutsiderMarkLayer;
import com.corvo.abilities.client.armor.CorvoArmorModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CorvoAbilitiesMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModModelLayers {
    public static final ModelLayerLocation CORVO_MASK = new ModelLayerLocation(
            new ResourceLocation(CorvoAbilitiesMod.MOD_ID, "corvo_mask"), "main"
    );
    public static final ModelLayerLocation CORVO_CHESTPLATE = new ModelLayerLocation(
            new ResourceLocation(CorvoAbilitiesMod.MOD_ID, "corvo_chestplate"), "main"
    );
    public static final ModelLayerLocation CORVO_LEGGINGS = new ModelLayerLocation(
            new ResourceLocation(CorvoAbilitiesMod.MOD_ID, "corvo_leggings"), "main"
    );
    public static final ModelLayerLocation CORVO_BOOTS = new ModelLayerLocation(
            new ResourceLocation(CorvoAbilitiesMod.MOD_ID, "corvo_boots"), "main"
    );

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CORVO_MASK, CorvoMaskModel::createBodyLayer);
        event.registerLayerDefinition(CORVO_CHESTPLATE, CorvoArmorModel::createChestplateLayer);
        event.registerLayerDefinition(CORVO_LEGGINGS, CorvoArmorModel::createLeggingsLayer);
        event.registerLayerDefinition(CORVO_BOOTS, CorvoArmorModel::createBootsLayer);
    }

    @SubscribeEvent
    public static void addPlayerLayers(EntityRenderersEvent.AddLayers event) {
        if (event.getSkin("default") instanceof PlayerRenderer defaultRenderer) {
            defaultRenderer.addLayer(new OutsiderMarkLayer(defaultRenderer, false));
        }
        if (event.getSkin("slim") instanceof PlayerRenderer slimRenderer) {
            slimRenderer.addLayer(new OutsiderMarkLayer(slimRenderer, true));
        }
    }
}
