package com.corvo.abilities.item;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.corvo.abilities.client.mask.CorvoMaskModel;
import com.corvo.abilities.client.mask.CorvoMaskTexture;
import com.corvo.abilities.client.mask.ModModelLayers;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class CorvoMaskItem extends ArmorItem {

    public CorvoMaskItem() {
        super(ModArmorMaterials.CORVO_ARMOR, Type.HELMET, new Properties()
                .stacksTo(1)
                .fireResistant()
                .rarity(Rarity.EPIC));
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return CorvoAbilitiesMod.MOD_ID + ":corvo_mask_dynamic";
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Выкована из почерневшей стали Пьеро Джоплином").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("Удерживайте [Z] + колёсико мыши для плавного 3-ступенчатого зума").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Полный сет Лорда-защитника: скорость, стойкость, неразрушимость").withStyle(ChatFormatting.DARK_RED));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private CorvoMaskModel armorModel;

            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(
                    LivingEntity livingEntity, ItemStack itemStack,
                    EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                CorvoMaskTexture.ensureRegistered();
                if (this.armorModel == null) {
                    this.armorModel = new CorvoMaskModel(
                            Minecraft.getInstance().getEntityModels().bakeLayer(ModModelLayers.CORVO_MASK)
                    );
                }
                return this.armorModel;
            }
        });
    }
}
