package com.warzone.drop.command;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.data.DropManager;
import com.warzone.drop.item.ModItems;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ModCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("warzone-drop")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            giveDropEquipment(sp);
                            return 1;
                        })
        );

        event.getDispatcher().register(
                Commands.literal("warzone-stop")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            DropManager.stopActiveDrop(sp.serverLevel());
                            sp.displayClientMessage(Component.literal("§c[WARZONE] §fВысадка остановлена."), true);
                            return 1;
                        })
        );
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        String text = event.getRawText().trim();
        if (text.equals("warzone-drop")) {
            event.setCanceled(true);
            giveDropEquipment(event.getPlayer());
        } else if (text.equals("warzone-stop")) {
            event.setCanceled(true);
            DropManager.stopActiveDrop(event.getPlayer().serverLevel());
            event.getPlayer().displayClientMessage(Component.literal("§c[WARZONE] §fВысадка остановлена."), true);
        }
    }

    private static void giveDropEquipment(ServerPlayer player) {
        ItemStack console = new ItemStack(ModItems.DROP_CONSOLE_ITEM.get());
        ItemStack tablet = new ItemStack(ModItems.DROP_TABLET.get());
        if (!player.getInventory().add(console)) player.drop(console, false);
        if (!player.getInventory().add(tablet)) player.drop(tablet, false);
        player.displayClientMessage(Component.literal("§a[WARZONE] §fВыданы Пульт управления высадкой и Тактический планшет!"), true);
    }
}
