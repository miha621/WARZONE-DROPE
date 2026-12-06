package com.warzone.drop.item;

import com.warzone.drop.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Сменный фильтр для противогаза (восстанавливает полные 2 минуты защиты от газа).
 * Нажмите ПКМ, чтобы заменить фильтр в надетом или лежащем в инвентаре противогазе.
 */
public class GasFilterItem extends Item {
    public GasFilterItem() {
        super(new Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack filterStack = player.getItemInHand(hand);
        ItemStack targetMask = findMaskNeedingFilter(player);

        if (targetMask.isEmpty()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("§7Противогаз не найден или его фильтр уже полон (2:00)."), true);
            }
            return InteractionResultHolder.pass(filterStack);
        }

        if (!level.isClientSide) {
            GasMaskItem.setFilterTicks(targetMask, GasMaskItem.MAX_FILTER_TICKS);
            if (!player.getAbilities().instabuild) {
                filterStack.shrink(1);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.FILTER_REPLACE.get(), SoundSource.PLAYERS, 1.0F, 1.15F);
            player.displayClientMessage(Component.literal("§a[ФИЛЬТР ЗАМЕНЁН] §fЗапас противогаза: §a2:00"), true);
        }

        return InteractionResultHolder.sidedSuccess(filterStack, level.isClientSide);
    }

    private static ItemStack findMaskNeedingFilter(Player player) {
        // 1. Сначала проверяем надетый противогаз
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (head.is(ModItems.GAS_MASK.get()) && GasMaskItem.getFilterTicks(head) < GasMaskItem.MAX_FILTER_TICKS) {
            return head;
        }
        // 2. Затем ищем в инвентаре противогаз с наименьшим остатком фильтра
        ItemStack best = ItemStack.EMPTY;
        int minTicks = GasMaskItem.MAX_FILTER_TICKS;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack inv = player.getInventory().getItem(i);
            if (inv.is(ModItems.GAS_MASK.get())) {
                int t = GasMaskItem.getFilterTicks(inv);
                if (t < minTicks) {
                    minTicks = t;
                    best = inv;
                }
            }
        }
        return best;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("[ПКМ] Заменить фильтр в противогазе (+2:00 защиты)").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal("Можно купить на Станции покупок или скрафтить").withStyle(ChatFormatting.GRAY));
    }
}
