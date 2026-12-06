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

public class WarzoneCashItem extends Item {
    public WarzoneCashItem() {
        super(new Properties().stacksTo(64).rarity(Rarity.UNCOMMON));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Валюта для Станции покупок ($100 за шт.)").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal("Также принимаются Изумруды").withStyle(ChatFormatting.GRAY));
    }
}
