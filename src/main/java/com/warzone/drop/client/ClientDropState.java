package com.warzone.drop.client;

import com.warzone.drop.data.DropManager;
import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.Map;

public class ClientDropState {
    private static final Map<Integer, Integer> PLAYER_STATES = new HashMap<>();

    public static void setPlayerState(int playerId, int state) {
        if (state == DropManager.STATE_NONE) {
            PLAYER_STATES.remove(playerId);
        } else {
            PLAYER_STATES.put(playerId, state);
        }
    }

    public static int getPlayerState(int playerId) {
        return PLAYER_STATES.getOrDefault(playerId, DropManager.STATE_NONE);
    }

    public static int getLocalState() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return DropManager.STATE_NONE;
        return getPlayerState(mc.player.getId());
    }

    public static void reset() {
        PLAYER_STATES.clear();
    }
}
