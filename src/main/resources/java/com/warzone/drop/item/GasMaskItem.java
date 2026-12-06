package com.warzone.drop.item;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.client.ClientModSetup;
import com.warzone.drop.client.GasMaskModel;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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

/**
 * Тактический противогаз (Warzone):
 * - Появляется в инвентаре сразу после прыжка из самолёта C-130.
 * - Один фильтр держится ровно 2 минуты (2400 тиков) активного пребывания в зелёном газе.
 * - После поломки фильтра (0 сек) его можно заменить новым фильтром (ПКМ фильтром или Shift+ПКМ противогазом).
 */
public class GasMaskItem extends ArmorItem {
    public static final int MAX_FILTER_TICKS = 2400; // 2 минуты = 120 секунд = 2400 тиков
    public static final String FILTER_KEY = "FilterTicks";

    public GasMaskItem() {
        super(ModArmorMaterials.GAS_MASK, Type.HELMET, new Properties()
                .stacksTo(1)
                .rarity(Rarity.RARE));
    }

    public static ItemStack createFreshMask() {
        ItemStack stack = new ItemStack(ModItems.GAS_MASK.get());
        setFilterTicks(stack, MAX_FILTER_TICKS);
        return stack;
    }

    public static int getFilterTicks(ItemStack stack) {
        if (!stack.is(ModItems.GAS_MASK.get())) return 0;
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(FILTER_KEY)) {
            return MAX_FILTER_TICKS; // Новый предмет из креатива сразу с полным фильтром
        }
        return Mth.clamp(tag.getInt(FILTER_KEY), 0, MAX_FILTER_TICKS);
    }

    public static void setFilterTicks(ItemStack stack, int ticks) {
        stack.getOrCreateTag().putInt(FILTER_KEY, Mth.clamp(ticks, 0, MAX_FILTER_TICKS));
    }

    public static boolean hasWorkingFilter(ItemStack stack) {
        return stack.is(ModItems.GAS_MASK.get()) && getFilterTicks(stack) > 0;
    }

    public static String formatTime(int ticks) {
        int sec = Math.max(0, (ticks + 19) / 20);
        return String.format("%d:%02d", sec / 60, sec % 60);
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * getFilterTicks(stack) / (float) MAX_FILTER_TICKS);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        float ratio = getFilterTicks(stack) / (float) MAX_FILTER_TICKS;
        if (ratio <= 0.0F) return 0xFF3232;
        if (ratio < 0.25F) return 0xFFA520;
        return 0x38E868;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int ticks = getFilterTicks(stack);

        // Если фильтр сломан (0) или игрок зажал Shift — пытаемся заменить фильтр из инвентаря!
        if (ticks == 0 || player.isShiftKeyDown()) {
            if (ticks < MAX_FILTER_TICKS && tryReplaceFilterFromInventory(player, stack)) {
                if (!level.isClientSide) {
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            ModSounds.FILTER_REPLACE.get(), SoundSource.PLAYERS, 1.0F, 1.15F);
                    player.displayClientMessage(Component.literal("§a[ПРОТИВОГАЗ] §fУстановлен новый фильтр (2:00)!"), true);
                }
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            } else if (ticks == 0) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.literal("§c[ПРОТИВОГАЗ] §fФильтр сломан! Нужен сменный фильтр."), true);
                }
                // Всё равно позволяем надеть на голову, если хотят
            }
        }
        return super.use(level, player, hand);
    }

    public static boolean tryReplaceFilterFromInventory(Player player, ItemStack maskStack) {
        if (!maskStack.is(ModItems.GAS_MASK.get())) return false;
        if (player.getAbilities().instabuild) {
            setFilterTicks(maskStack, MAX_FILTER_TICKS);
            return true;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack inv = player.getInventory().getItem(i);
            if (inv.is(ModItems.GAS_FILTER.get())) {
                inv.shrink(1);
                setFilterTicks(maskStack, MAX_FILTER_TICKS);
                return true;
            }
        }
        return false;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return WarzoneDropMod.MOD_ID + ":textures/models/armor/gas_mask_armor.png";
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        int ticks = getFilterTicks(stack);
        if (ticks > 0) {
            tooltip.add(Component.literal("Фильтр: " + formatTime(ticks) + " / 2:00").withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.literal("ФИЛЬТР СЛОМАН! (0:00)").withStyle(ChatFormatting.RED));
            tooltip.add(Component.literal("Нажмите ПКМ сменным фильтром для замены").withStyle(ChatFormatting.YELLOW));
        }
        tooltip.add(Component.literal("Защищает от зелёного газа зоны (работает на голове и в инвентаре)").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GasMaskModel model;

            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(
                    LivingEntity livingEntity, ItemStack itemStack,
                    EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                if (this.model == null) {
                    this.model = new GasMaskModel(
                            Minecraft.getInstance().getEntityModels().bakeLayer(ClientModSetup.GAS_MASK_LAYER)
                    );
                }
                return this.model;
            }
        });
    }
}
