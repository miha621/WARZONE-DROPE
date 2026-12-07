package com.warzone.drop.network;

import com.warzone.drop.data.WarzonePlayerData;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Пакет запуска сканирования БПЛА после завершения анимации нажатия кнопки «СКАН» на 3D-планшете:
 * активирует БПЛА на 25 секунд и полностью расходует предмет из инвентаря игрока!
 */
public class ActivateUavC2SPacket {
    private final boolean mainHand;

    public ActivateUavC2SPacket(InteractionHand hand) {
        this.mainHand = (hand == InteractionHand.MAIN_HAND);
    }

    public ActivateUavC2SPacket(FriendlyByteBuf buf) {
        this.mainHand = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(mainHand);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;

        InteractionHand hand = mainHand ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack held = sp.getItemInHand(hand);

        boolean consumed = false;
        if (held.is(ModItems.UAV_TABLET.get())) {
            held.shrink(1);
            consumed = true;
        } else {
            for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                ItemStack st = sp.getInventory().getItem(i);
                if (st.is(ModItems.UAV_TABLET.get())) {
                    st.shrink(1);
                    consumed = true;
                    break;
                }
            }
        }
        if (!consumed) return;

        sp.inventoryMenu.broadcastChanges();
        WarzonePlayerData.activateUav(sp, 500); // 25 секунд радара БПЛА
        sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                ModSounds.UAV_ONLINE.get(), SoundSource.PLAYERS, 1.0F, 1.35F);
        sp.displayClientMessage(Component.literal("§b[БПЛА В ВОЗДУХЕ] §fСканирование целей запущено на 25 секунд!"), true);
    }
}
