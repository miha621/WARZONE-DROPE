package com.warzone.drop.client.armor;

import com.warzone.drop.client.ClientModSetup;
import com.warzone.drop.item.TacticalArmorItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Изолированный клиентский хелпер 3D-брони (по архитектуре ExoHeavyBlackItem из Survival Instinct):
 * - Для каждого комплекта («Никто», «Гоуст», «Зик») и каждого слота (HEAD / CHEST / LEGS / FEET)
 *   кэшируется отдельный HumanoidModel с раздельными waist, left_shoe и right_shoe.
 */
public class ClientArmorHelper {
    private static final Map<EquipmentSlot, HumanoidModel<LivingEntity>> NIKTO_SLOTS = new EnumMap<>(EquipmentSlot.class);
    private static final Map<EquipmentSlot, HumanoidModel<LivingEntity>> GHOST_SLOTS = new EnumMap<>(EquipmentSlot.class);
    private static final Map<EquipmentSlot, HumanoidModel<LivingEntity>> ZIK_SLOTS   = new EnumMap<>(EquipmentSlot.class);

    public static HumanoidModel<?> getArmorModel(int style, LivingEntity living,
                                                 EquipmentSlot slot, HumanoidModel<?> original) {
        Map<EquipmentSlot, HumanoidModel<LivingEntity>> cache;
        ModelLayerLocation layer;
        if (style == TacticalArmorItem.STYLE_GHOST) {
            cache = GHOST_SLOTS;
            layer = ClientModSetup.GHOST_ARMOR_LAYER;
        } else if (style == TacticalArmorItem.STYLE_ZIK) {
            cache = ZIK_SLOTS;
            layer = ClientModSetup.ZIK_ARMOR_LAYER;
        } else {
            cache = NIKTO_SLOTS;
            layer = ClientModSetup.NIKTO_ARMOR_LAYER;
        }

        if (cache.isEmpty()) {
            buildSlotModels(layer, cache);
        }
        HumanoidModel<LivingEntity> model = cache.getOrDefault(slot, cache.get(EquipmentSlot.CHEST));
        model.crouching = living.isShiftKeyDown();
        model.riding = original.riding;
        model.young = living.isBaby();
        return model;
    }

    private static void buildSlotModels(ModelLayerLocation layer, Map<EquipmentSlot, HumanoidModel<LivingEntity>> out) {
        ModelPart root = Minecraft.getInstance().getEntityModels().bakeLayer(layer);
        ModelPart empty = new ModelPart(Collections.emptyList(), Collections.emptyMap());

        out.put(EquipmentSlot.HEAD, new HumanoidModel<>(new ModelPart(Collections.emptyList(), Map.of(
                "head", root.getChild("head"),
                "hat", empty,
                "body", empty,
                "right_arm", empty,
                "left_arm", empty,
                "right_leg", empty,
                "left_leg", empty
        ))));

        out.put(EquipmentSlot.CHEST, new HumanoidModel<>(new ModelPart(Collections.emptyList(), Map.of(
                "head", empty,
                "hat", empty,
                "body", root.getChild("body"),
                "right_arm", root.getChild("right_arm"),
                "left_arm", root.getChild("left_arm"),
                "right_leg", empty,
                "left_leg", empty
        ))));

        out.put(EquipmentSlot.LEGS, new HumanoidModel<>(new ModelPart(Collections.emptyList(), Map.of(
                "head", empty,
                "hat", empty,
                "body", root.getChild("waist"),
                "right_arm", empty,
                "left_arm", empty,
                "right_leg", root.getChild("right_leg"),
                "left_leg", root.getChild("left_leg")
        ))));

        out.put(EquipmentSlot.FEET, new HumanoidModel<>(new ModelPart(Collections.emptyList(), Map.of(
                "head", empty,
                "hat", empty,
                "body", empty,
                "right_arm", empty,
                "left_arm", empty,
                "right_leg", root.getChild("right_shoe"),
                "left_leg", root.getChild("left_shoe")
        ))));
    }
}
