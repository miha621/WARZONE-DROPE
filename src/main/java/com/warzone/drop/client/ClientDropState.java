package com.warzone.drop.client;

import com.warzone.drop.data.DropManager;
import com.warzone.drop.data.WarzonePlayerData;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ClientDropState {
    public static class TacticalPing {
        public final String owner;
        public final double x, y, z;
        public int ticksLeft;

        public TacticalPing(String owner, double x, double y, double z, int ticksLeft) {
            this.owner = owner; this.x = x; this.y = y; this.z = z; this.ticksLeft = ticksLeft;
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

    // Плавное состояние газовой зоны (интерполяция 60-240 FPS!)
    public static boolean zoneActive = false;
    public static double zoneCenterX = 0.0;
    public static double zoneCenterZ = 0.0;
    public static float prevZoneRadius = 260.0F;
    public static float zoneCurrentRadius = 260.0F;
    public static float zoneStartRadius = 260.0F;
    public static float zoneTargetRadius = 180.0F;
    public static int zoneStage = 1;
    public static int zoneTotalStages = 4;
    public static boolean zoneShrinking = false;
    public static int zoneTimerTicks = 0;
    public static int zoneMaxTicks = 1;
    public static float zoneBaseDamage = 1.0F;

    // Анимация надевания/снятия противогаза (14 тиков плавного скольжения визора)
    public static final int GAS_MASK_ANIM_MAX = 14;
    public static int gasMaskAnimTicks = 0;
    public static boolean gasMaskPuttingOn = true;

    // Боевой HUD и состояние НОКАУТА / САМОРЕАНИМАЦИИ
    public static int localArmorPoints = 0;
    public static int localUavTicks = 0;
    public static final List<UavContact> UAV_CONTACTS = new ArrayList<>();
    public static final List<TacticalPing> ACTIVE_PINGS = new ArrayList<>();

    private static final Set<Integer> DOWNED_PLAYERS = new HashSet<>();
    private static final Set<Integer> REVIVING_PLAYERS = new HashSet<>();
    public static boolean localDowned = false;
    public static int localBleedoutTicks = 0;
    public static int localReviveTicks = 0;
    public static boolean localReviving = false;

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

    public static void updateGasZone(boolean active, double cx, double cz,
                                     float curR, float startR, float tgtR,
                                     int stage, int totalStages, boolean shrinking,
                                     int timerTicks, int maxTicks, float baseDamage) {
        boolean firstActivation = !zoneActive && active;
        zoneActive = active;
        zoneCenterX = cx;
        zoneCenterZ = cz;
        zoneStartRadius = startR;
        zoneTargetRadius = tgtR;
        zoneStage = stage;
        zoneTotalStages = totalStages;
        zoneShrinking = shrinking;
        zoneTimerTicks = timerTicks;
        zoneMaxTicks = Math.max(1, maxTicks);
        zoneBaseDamage = baseDamage;

        if (firstActivation || Math.abs(zoneCurrentRadius - curR) > 8.0F) {
            zoneCurrentRadius = curR;
            prevZoneRadius = curR;
        } else {
            // Мягкая подтяжка без скачков
            zoneCurrentRadius = Mth.lerp(0.35F, zoneCurrentRadius, curR);
        }
    }

    public static float getInterpolatedZoneRadius(float partialTick) {
        return Mth.lerp(partialTick, prevZoneRadius, zoneCurrentRadius);
    }

    public static void triggerGasMaskAnim(boolean puttingOn) {
        gasMaskPuttingOn = puttingOn;
        gasMaskAnimTicks = GAS_MASK_ANIM_MAX;
    }

    public static void updateDownedState(int playerId, boolean downed, int bleedoutTicks, int reviveTicks, boolean reviving) {
        if (downed) DOWNED_PLAYERS.add(playerId);
        else DOWNED_PLAYERS.remove(playerId);

        if (downed && reviving) REVIVING_PLAYERS.add(playerId);
        else REVIVING_PLAYERS.remove(playerId);

        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            Entity e = mc.level.getEntity(playerId);
            if (e instanceof Player p) {
                boolean old = p.getPersistentData().getBoolean(WarzonePlayerData.DOWNED_KEY);
                p.getPersistentData().putBoolean(WarzonePlayerData.DOWNED_KEY, downed);
                if (old != downed) p.refreshDimensions();
            }
        }
        if (mc.player != null && mc.player.getId() == playerId) {
            localDowned = downed;
            localBleedoutTicks = bleedoutTicks;
            localReviveTicks = reviveTicks;
            localReviving = reviving;
        }
    }

    public static boolean isPlayerDowned(int playerId) { return DOWNED_PLAYERS.contains(playerId); }
    public static boolean isPlayerReviving(int playerId) { return REVIVING_PLAYERS.contains(playerId); }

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
        ACTIVE_PINGS.removeIf(p -> p.owner.equals(owner));
        ACTIVE_PINGS.add(new TacticalPing(owner, x, y, z, 320));
    }

    public static void tickClient() {
        if (localUavTicks > 0) localUavTicks--;
        if (gasMaskAnimTicks > 0) gasMaskAnimTicks--;

        // Непрерывное плавное сужение радиуса газовой зоны каждый тик!
        prevZoneRadius = zoneCurrentRadius;
        if (zoneActive) {
            if (zoneTimerTicks > 0) zoneTimerTicks--;
            if (zoneShrinking && zoneMaxTicks > 0) {
                float step = (zoneStartRadius - zoneTargetRadius) / (float) zoneMaxTicks;
                zoneCurrentRadius = Math.max(zoneTargetRadius, zoneCurrentRadius - Math.max(0.0F, step));
            }
        }

        if (localDowned) {
            if (localReviving) {
                localReviveTicks = Math.min(WarzonePlayerData.SELF_REVIVE_NEEDED_TICKS, localReviveTicks + 1);
            } else if (localBleedoutTicks > 0) {
                localBleedoutTicks--;
            }
        }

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
        gasMaskAnimTicks = 0;
        localArmorPoints = 0;
        localUavTicks = 0;
        UAV_CONTACTS.clear();
        ACTIVE_PINGS.clear();
        DOWNED_PLAYERS.clear();
        REVIVING_PLAYERS.clear();
        localDowned = false;
        localBleedoutTicks = 0;
        localReviveTicks = 0;
        localReviving = false;
    }
}
