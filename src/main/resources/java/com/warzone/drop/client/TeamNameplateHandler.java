package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.data.TeamManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Скрывает никнеймы всех противников: игрок видит никнеймы ТОЛЬКО своей команды!
 * У союзников над головой отображается цветной тег отряда (и пометка [НОКАУТ], если союзник упал).
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class TeamNameplateHandler {

    @SubscribeEvent
    public static void onRenderNameTag(RenderNameTagEvent event) {
        if (!(event.getEntity() instanceof Player target)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || target == mc.player) return;

        if (!ClientDropState.isTeammateOfLocal(target)) {
            // Противник (или чужой соло-игрок) — полностью скрываем никнейм!
            event.setResult(Event.Result.DENY);
            return;
        }

        // Союзник — показываем никнейм в цвете команды + статус нокаута
        int team = ClientDropState.getPlayerTeam(target.getUUID());
        String colorCode = (team >= 1 && team <= TeamManager.MAX_TEAMS)
                ? TeamManager.TEAM_FORMATS[team].toString() : "§a";
        String downedTag = ClientDropState.isPlayerDowned(target.getId()) ? " §c[НОКАУТ - F]" : "";
        event.setContent(Component.literal(colorCode + "[" + team + "] " + target.getName().getString() + downedTag));
        event.setResult(Event.Result.ALLOW);
    }
}
