package com.warzone.drop.item;

import com.warzone.drop.client.ClientDropHelper;
import com.warzone.drop.client.tablet.UavTabletItemRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * 3D Планшет БПЛА-разведчика (Warzone v3.3.0):
 * - При взятии в руки персонаж левой рукой нажимает на экран и включает радар.
 * - При нажатии ПКМ персонаж снова нажимает левой рукой на кнопку «СКАН», запускает БПЛА на 25с,
 *   после чего планшет расходуется и пропадает из инвентаря!
 */
public class UavItem extends Item {
    public UavItem() {
        super(new Properties().stacksTo(4).rarity(Rarity.RARE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientDropHelper.triggerUavScan(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("3D Планшет БПЛА-разведчика (Warzone)").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("[ПКМ] Нажать «СКАН» — запуск радара на 25с (предмет тратится)").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private UavTabletItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new UavTabletItemRenderer();
                }
                return this.renderer;
            }
        });
    }
}
