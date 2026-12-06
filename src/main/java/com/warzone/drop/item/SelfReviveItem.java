package com.warzone.drop.item;

import com.warzone.drop.client.syringe.SelfReviveItemRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class SelfReviveItem extends Item {
    public SelfReviveItem() {
        super(new Properties().stacksTo(4).rarity(Rarity.EPIC));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("3D Шприц самореанимации (Warzone)").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal("В нокауте отползите в укрытие и удерживайте [R]").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("или [ПКМ] шприцом 4 сек — персонаж вколет его в ногу!").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private SelfReviveItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new SelfReviveItemRenderer();
                }
                return this.renderer;
            }
        });
    }
}
