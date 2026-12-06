package com.warzone.drop.client;

import com.warzone.drop.data.DropManager;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class ClientDropState {
    public static class TacticalPing {
        public final String owner;
        public final double x, y, z;
        public int ticksLeft;

        public TacticalPing(String owner, double x, double y, double z, int ticksLeft) {
            this.owner = owner;
            this.x = x; this.y = y; this.z = z;
            this.ticksLeft = ticksLeft;
        }
    }

    public static class UavContact {
        public final float relX, relZ;
        public final boolean isPlayer;
        public UavContact(float relX, float relZ, boolean isPlayer) {
            this.relX = relX; this.relZ = relZ; this.isPlayer = isPlayer;
        }
    }

    private static final Map<Integer, Integer> PLAYER_STATES = new HashMap<>();

    // Состояние газовой зоны на клиенте
    public static boolean zoneActive = false;
    public static double zoneCenterX = 0.0;
    public static double zoneCenterZ = 0.0;
    public static float zoneCurrentRadius = 260.0F;
    public static float zoneTargetRadius = 180.0F;
    public static int zoneStage = 1;
    public static int zoneTotalStages = 4;
    public static boolean zoneShrinking = false;
    public static int zoneTimerTicks = 0;
    public static float zoneBaseDamage = 1.0F;

    // Боевой HUD игрока (бронепластины, БПЛА, контакты радара, метки)
    public static int localArmorPoints = 0;
    public static int localUavTicks = 0;
    public static final List<UavContact> UAV_CONTACTS = new ArrayList<>();
    public static final List<TacticalPing> ACTIVE_PINGS = new ArrayList<>();

    public static void setPlayerState(int playerId, int state) {
        if (state == DropManager.STATE_NONE) PLAYER_STATES.remove(playerId);
        else PLAYER_STATES.put(playerId, state);
    }

    public static int getPlayerState(int playerId) {
        return PLAYER_STATES.getOrDefault(playerId, DropManager.STATE_NONE);
    }

    public static int getLocalState() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? DropManager.STATE_NONE : getPlayerState(mc.player.getId());
    }

    public static void updateGasZone(boolean active, double cx, double cz, float curR, float tgtR,
                                     int stage, int totalStages, boolean shrinking, int timerTicks, float baseDamage) {
        zoneActive = active;
        zoneCenterX = cx;
        zoneCenterZ = cz;
        zoneCurrentRadius = curR;
        zoneTargetRadius = tgtR;
        zoneStage = stage;
        zoneTotalStages = totalStages;
        zoneShrinking = shrinking;
        zoneTimerTicks = timerTicks;
        zoneBaseDamage = baseDamage;
    }

    public static void updatePlayerWarzoneHud(int armorPoints, int uavTicks) {
        localArmorPoints = armorPoints;
        localUavTicks = uavTicks;
        if (uavTicks <= 0) UAV_CONTACTS.clear();
    }

    public static void updateUavContacts(List<Float> relX, List<Float> relZ, List<Boolean> isPlayer) {
        UAV_CONTACTS.clear();
        for (int i = 0; i < relX.size(); i++) {
            UAV_CONTACTS.add(new UavContact(relX.get(i), relZ.get(i), isPlayer.get(i)));
        }
    }

    public static void addPing(String owner, double x, double y, double z) {
        // У каждого игрока активна 1 последняя метка (заменяем старую, чтобы не захламлять экран)
        ACTIVE_PINGS.removeIf(p -> p.owner.equals(owner));
        ACTIVE_PINGS.add(new TacticalPing(owner, x, y, z, 320)); // 16 секунд
    }

    public static void tickClient() {
        if (localUavTicks > 0) localUavTicks--;
        if (zoneActive && zoneTimerTicks > 0) zoneTimerTicks--;

        Iterator<TacticalPing> it = ACTIVE_PINGS.iterator();
        while (it.hasNext()) {
            TacticalPing p = it.next();
            p.ticksLeft--;
            if (p.ticksLeft <= 0) it.remove();
        }
    }

    public static void reset() {
        PLAYER_STATES.clear();
        zoneActive = false;
        localArmorPoints = 0;
        localUavTicks = 0;
        UAV_CONTACTS.clear();
        ACTIVE_PINGS.clear();
    }
}
