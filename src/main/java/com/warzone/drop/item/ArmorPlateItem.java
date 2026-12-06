package com.warzone.drop.item;

import com.warzone.drop.data.WarzonePlayerData;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Тактическая бронепластина Warzone:
 * Удерживайте ПКМ 1.5 секунды (30 тиков), чтобы вставить 1 синюю пластину (макс. 3 пластины в HUD).
 */
public class ArmorPlateItem extends Item {
    public ArmorPlateItem() {
        super(new Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 30; // 1.5 секунды
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (WarzonePlayerData.getArmorPoints(sp) >= WarzonePlayerData.MAX_ARMOR_POINTS) {
                sp.displayClientMessage(Component.literal("§b[БРОНЯ] §fВсе 3 бронепластины уже установлены!"), true);
                return InteractionResultHolder.pass(stack);
            }
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer sp) {
            if (WarzonePlayerData.insertArmorPlate(sp)) {
                if (!sp.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                level.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                        ModSounds.PLATE_INSERT.get(), SoundSource.PLAYERS, 1.0F, 1.2F);
                int plates = (int) Math.ceil(WarzonePlayerData.getArmorPoints(sp) / 50.0);
                sp.displayClientMessage(Component.literal("§b[БРОНЯ] §fПластина вставлена (" + plates + "/3)"), true);
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Удерживайте [ПКМ] 1.5 сек для установки пластины").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Максимум 3 синих слота — поглощают боевой урон").withStyle(ChatFormatting.GRAY));
    }
}
