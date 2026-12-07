package com.warzone.drop.item;

import com.warzone.drop.client.ClientDropHelper;
import com.warzone.drop.client.tablet.TestTabletItemRenderer;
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
 * Второй 3D-планшет: Тестовый планшет кат-сцен и механик (Warzone v3.0.0).
 * Позволяет в 1 клик протестировать C-130, ракету, вертолёт победы, ГУЛАГ (vs Босс / 1v1), парашют и шприц!
 */
public class TestTabletItem extends Item {
    public TestTabletItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientDropHelper.openTestScreen());
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("3D Тестовый планшет кат-сцен и механик (Warzone)").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("[ПКМ] Тест C-130, Ракеты, Вертолёта, ГУЛАГа, Парашюта и Шприца").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private TestTabletItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new TestTabletItemRenderer();
                }
                return this.renderer;
            }
        });
    }
}
