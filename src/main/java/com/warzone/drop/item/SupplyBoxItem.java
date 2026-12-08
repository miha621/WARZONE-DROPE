package com.warzone.drop.item;

import com.warzone.drop.block.SupplyBoxBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SupplyBoxItem extends BlockItem {
    private final boolean legendary;

    public SupplyBoxItem(Block block, boolean legendary) {
        super(block, new Properties().rarity(legendary ? Rarity.EPIC : Rarity.RARE));
        this.legendary = legendary;
    }

    @Override
    protected @Nullable BlockState getPlacementState(BlockPlaceContext context) {
        BlockState base = super.getPlacementState(context);
        if (base == null) return null;
        return base.setValue(SupplyBoxBlock.LEGENDARY, this.legendary)
                .setValue(SupplyBoxBlock.OPENED, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        if (legendary) {
            tooltip.add(Component.literal("Редкий легендарный ящик: $400–$600 + топ-расходники").withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.add(Component.literal("Тактический ящик: $200–$300 + пластины и фильтры").withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.literal("Шприцы самореанимации — только в Станции покупок").withStyle(ChatFormatting.GRAY));
    }
}
