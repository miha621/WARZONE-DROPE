package com.warzone.drop.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SelfReviveItem extends Item {
    public SelfReviveItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Пассивный предмет в инвентаре").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal("Спасает от смертельного урона один раз и восстанавливает здоровье").withStyle(ChatFormatting.GRAY));
    }
}
