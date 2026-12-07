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

/**
 * Детализированная объёмная 3D-броня оперативников Warzone («Никто» и «Гоуст»).
 */
public class TacticalArmorItem extends ArmorItem {
    private final boolean isGhost;

    public TacticalArmorItem(ArmorMaterial material, Type type, boolean isGhost) {
        super(material, type, new Properties().stacksTo(1).rarity(Rarity.EPIC));
        this.isGhost = isGhost;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return WarzoneDropMod.MOD_ID + (isGhost
                ? ":textures/models/armor/ghost_armor.png"
                : ":textures/models/armor/nikto_armor.png");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        if (isGhost) {
            tooltip.add(Component.literal("Комплект оперативника «Гоуст» (Task Force 141)").withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.literal("Объёмная 3D тактическая экипировка Warzone").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal("Комплект оперативника «Никто» (Spetsnaz / MP-0)").withStyle(ChatFormatting.DARK_RED));
            tooltip.add(Component.literal("Объёмная 3D тяжёлая штурмовая броня Warzone").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(
                    LivingEntity livingEntity, ItemStack itemStack,
                    EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                return ClientArmorHelper.getArmorModel(isGhost, equipmentSlot);
            }
        });
    }
}
