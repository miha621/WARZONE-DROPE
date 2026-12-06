package com.corvo.abilities.command;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.corvo.abilities.data.CorvoData;
import com.corvo.abilities.item.ModItems;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Полностью скрытая активация способностей и брони Корво через CommandEvent:
 * - Не регистрируется в дереве команд -> вообще НЕ видна друзьям через автодополнение Tab!
 * - Работает даже без прав оператора (OP) и не отправляет уведомлений в чат/админам!
 * - Без частиц, звуков и вспышек вокруг игрока.
 *
 * Команды:
 *   /gamerule waterFireGhost        (или /gamerule waterFireGhost true)  — тихо включить способности
 *   /gamerule waterFireGhost false                                       — тихо скрыть/выключить способности
 *   /gamerule waterFireGhost kit                                         — тихо выдать броню Корво
 */
@Mod.EventBusSubscriber(modid = CorvoAbilitiesMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ModCommands {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCommand(CommandEvent event) {
        String raw = event.getParseResults().getReader().getString().trim();
        if (raw.startsWith("/")) {
            raw = raw.substring(1).trim();
        }
        // Нормализуем множественные пробелы
        String normalized = raw.replaceAll("\s+", " ");

        boolean isEnable = normalized.equals("gamerule waterFireGhost")
                || normalized.equals("gamerule waterFireGhost true");
        boolean isDisable = normalized.equals("gamerule waterFireGhost false");
        boolean isArmor = normalized.equals("gamerule waterFireGhost kit");

        if (!isEnable && !isDisable && !isArmor) {
            return;
        }

        CommandSourceStack source = event.getParseResults().getContext().getSource();
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return;
        }

        // Отменяем выполнение до Brigadier: нет ошибки, нет проверки OP, нет оповещения другим игрокам!
        event.setCanceled(true);

        if (isEnable) {
            CorvoData.grantMark(player, true);
            // Безобидное сообщение, видимое ТОЛЬКО вам
            player.displayClientMessage(Component.literal("Игровое правило waterFireGhost установлено: true"), false);
        } else if (isDisable) {
            CorvoData.grantMark(player, false);
            player.displayClientMessage(Component.literal("Игровое правило waterFireGhost установлено: false"), false);
        } else {
            giveCorvoArmorSetSilently(player);
            player.displayClientMessage(Component.literal("Игровое правило waterFireGhost синхронизировано"), false);
        }
    }

    private static void giveCorvoArmorSetSilently(ServerPlayer player) {
        equipOrGive(player, EquipmentSlot.HEAD, new ItemStack(ModItems.CORVO_MASK.get()));
        equipOrGive(player, EquipmentSlot.CHEST, new ItemStack(ModItems.CORVO_CHESTPLATE.get()));
        equipOrGive(player, EquipmentSlot.LEGS, new ItemStack(ModItems.CORVO_LEGGINGS.get()));
        equipOrGive(player, EquipmentSlot.FEET, new ItemStack(ModItems.CORVO_BOOTS.get()));
    }

    private static void equipOrGive(ServerPlayer player, EquipmentSlot slot, ItemStack stack) {
        if (player.getItemBySlot(slot).isEmpty()) {
            player.setItemSlot(slot, stack);
        } else if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
