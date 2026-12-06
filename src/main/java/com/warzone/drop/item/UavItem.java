package com.warzone.drop.item;

import com.warzone.drop.data.WarzonePlayerData;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class UavItem extends Item {
    public UavItem() {
        super(new Properties().stacksTo(4).rarity(Rarity.RARE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            WarzonePlayerData.activateUav(sp, 500); // 25 секунд радара
            if (!sp.getAbilities().instabuild) {
                stack.shrink(1);
            }
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    ModSounds.UAV_ONLINE.get(), SoundSource.PLAYERS, 1.0F, 1.35F);
            sp.displayClientMessage(Component.literal("§b[БПЛА В ВОЗДУХЕ] §fСканирование целей на 25 секунд!"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("[ПКМ] Запустить БПЛА-разведчик на 25 секунд").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Показывает игроков и врагов на мини-радаре HUD").withStyle(ChatFormatting.GRAY));
    }
}
