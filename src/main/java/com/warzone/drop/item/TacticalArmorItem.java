package com.warzone.drop.item;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.client.armor.ClientArmorHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class TacticalArmorItem extends ArmorItem {
    public static final int STYLE_NIKTO = 0;
    public static final int STYLE_GHOST = 1;
    public static final int STYLE_ZIK   = 2;

    private final int style;

    public TacticalArmorItem(ArmorMaterial material, Type type, int style) {
        super(material, type, new Properties().stacksTo(1).rarity(Rarity.EPIC));
        this.style = style;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return switch (style) {
            case STYLE_GHOST -> WarzoneDropMod.MOD_ID + ":textures/models/armor/ghost_armor.png";
            case STYLE_ZIK   -> WarzoneDropMod.MOD_ID + ":textures/models/armor/zik_armor.png";
            default          -> WarzoneDropMod.MOD_ID + ":textures/models/armor/nikto_armor.png";
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        switch (style) {
            case STYLE_GHOST -> tooltip.add(Component.literal("Комплект оперативника «Гоуст» (Task Force 141)").withStyle(ChatFormatting.AQUA));
            case STYLE_ZIK   -> tooltip.add(Component.literal("Комплект бойца «Зик» (Солдат-защитник)").withStyle(ChatFormatting.GOLD));
            default          -> tooltip.add(Component.literal("Комплект оперативника «Никто» (Spetsnaz / MP-0)").withStyle(ChatFormatting.DARK_RED));
        }
        tooltip.add(Component.literal("Характеристики Exo Heavy: 27 брони, Твёрдость 16, Стойкость 40%").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(
                    LivingEntity livingEntity, ItemStack itemStack,
                    EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                return ClientArmorHelper.getArmorModel(style, livingEntity, equipmentSlot, original);
            }
        });
    }
}
