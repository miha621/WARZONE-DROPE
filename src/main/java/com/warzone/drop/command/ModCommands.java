package com.warzone.drop.command;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.data.DropManager;
import com.warzone.drop.data.GasZoneManager;
import com.warzone.drop.data.GulagManager;
import com.warzone.drop.data.TeamManager;
import com.warzone.drop.item.GasMaskItem;
import com.warzone.drop.item.ModItems;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ModCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("warzone-drop")
                        .executes(ctx -> {
                            giveAllKit(ctx.getSource().getPlayerOrException());
                            return 1;
                        })
        );

        event.getDispatcher().register(
                Commands.literal("warzone-extract")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            launchExtractionForPlayerTeam(sp);
                            return 1;
                        })
        );

        event.getDispatcher().register(
                Commands.literal("warzone-stop")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            GulagManager.forceStopAll(sp.serverLevel());
                            DropManager.stopActiveDrop(sp.serverLevel());
                            GasZoneManager.stopZone(sp.serverLevel());
                            sp.displayClientMessage(Component.literal("§c[WARZONE] §fВысадка, матч и газовая зона остановлены."), true);
                            return 1;
                        })
        );

        event.getDispatcher().register(
                Commands.literal("warzone-zone-stop")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            GasZoneManager.stopZone(sp.serverLevel());
                            sp.displayClientMessage(Component.literal("§c[ГАЗОВАЯ ЗОНА] §fЗона отключена."), true);
                            return 1;
                        })
        );
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        String text = event.getRawText().trim();
        if (text.equals("warzone-drop")) {
            event.setCanceled(true);
            giveAllKit(event.getPlayer());
        } else if (text.equals("warzone-extract")) {
            event.setCanceled(true);
            launchExtractionForPlayerTeam(event.getPlayer());
        } else if (text.equals("warzone-stop")) {
            event.setCanceled(true);
            DropManager.stopActiveDrop(event.getPlayer().serverLevel());
            GasZoneManager.stopZone(event.getPlayer().serverLevel());
            event.getPlayer().displayClientMessage(Component.literal("§c[WARZONE] §fВысадка, матч и газовая зона остановлены."), true);
        } else if (text.equals("warzone-zone-stop")) {
            event.setCanceled(true);
            GasZoneManager.stopZone(event.getPlayer().serverLevel());
            event.getPlayer().displayClientMessage(Component.literal("§c[ГАЗОВАЯ ЗОНА] §fЗона отключена."), true);
        }
    }

    public static void launchExtractionForPlayerTeam(ServerPlayer sp) {
        List<ServerPlayer> winners = new ArrayList<>();
        int myTeam = TeamManager.getTeam(sp.getUUID());
        if (myTeam > 0) {
            for (ServerPlayer p : sp.serverLevel().players()) {
                if (p.isAlive() && TeamManager.getTeam(p.getUUID()) == myTeam) winners.add(p);
            }
        }
        if (winners.isEmpty()) winners.add(sp);
        TeamManager.triggerVictoryExtraction(sp.serverLevel(), winners);
    }

    private static void giveAllKit(ServerPlayer player) {
        give(player, new ItemStack(ModItems.DROP_CONSOLE_ITEM.get()));
        give(player, new ItemStack(ModItems.ZONE_GENERATOR_ITEM.get()));
        give(player, new ItemStack(ModItems.GULAG_CONSOLE_ITEM.get()));
        give(player, new ItemStack(ModItems.BUY_STATION_ITEM.get()));
        give(player, new ItemStack(ModItems.DROP_TABLET.get()));
        give(player, new ItemStack(ModItems.TEST_TABLET.get()));
        give(player, GasMaskItem.createFreshMask());
        give(player, new ItemStack(ModItems.GAS_FILTER.get(), 2));
        give(player, new ItemStack(ModItems.ARMOR_PLATE.get(), 3));
        give(player, new ItemStack(ModItems.SELF_REVIVE.get(), 1));
        give(player, new ItemStack(ModItems.WARZONE_CASH.get(), 16));
        player.displayClientMessage(Component.literal("§a[WARZONE] §fВыдан 3D Командный стол, Генератор зоны, Станция покупок, Шприц и снаряжение!"), true);
    }

    private static void give(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }
}
