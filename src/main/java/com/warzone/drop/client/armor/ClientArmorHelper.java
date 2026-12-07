package com.warzone.drop.client.armor;

import com.warzone.drop.client.ClientModSetup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Изолированный клиентский хелпер для 3D-моделей брони «Никто» и «Гоуст»
 * (выделенный сервер никогда не загружает этот класс).
 */
public class ClientArmorHelper {
    private static NiktoArmorModel niktoModel;
    private static GhostArmorModel ghostModel;

    public static HumanoidModel<?> getArmorModel(boolean isGhost, EquipmentSlot slot) {
        if (isGhost) {
            if (ghostModel == null) {
                ghostModel = new GhostArmorModel(
                        Minecraft.getInstance().getEntityModels().bakeLayer(ClientModSetup.GHOST_ARMOR_LAYER));
            }
            ghostModel.applySlotVisibility(slot);
            return ghostModel;
        } else {
            if (niktoModel == null) {
                niktoModel = new NiktoArmorModel(
                        Minecraft.getInstance().getEntityModels().bakeLayer(ClientModSetup.NIKTO_ARMOR_LAYER));
            }
            niktoModel.applySlotVisibility(slot);
            return niktoModel;
        }
    }
}
