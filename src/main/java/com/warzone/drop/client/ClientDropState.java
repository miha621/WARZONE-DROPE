package com.warzone.drop.client;

import com.warzone.drop.data.DropManager;
import com.warzone.drop.data.GulagManager;
import com.warzone.drop.data.WarzonePlayerData;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ClientDropState {
    public static class UavContact {
        public final float relX, relZ;
        public final boolean isPlayer;
        public UavContact(float relX, float relZ, boolean isPlayer) {
            this.relX = relX; this.relZ = relZ; this.isPlayer = isPlayer;
        }
    }

    public static class TeamRevealMarker {
        public final UUID uuid;
        public final float x, y, z;
        public final int teamId;
        public TeamRevealMarker(UUID uuid, float x, float y, float z, int teamId) {
            this.uuid = uuid; this.x = x; this.y = y; this.z = z; this.teamId = teamId;
        }
    }

    private static final Map<Integer, Integer> PLAYER_STATES = new HashMap<>();

    // Команды, жизни, киллы, наблюдатели и подсветка карты
    public static int maxTeamSize = 4;
    public static int maxLivesPerPlayer = 5;
    public static boolean matchActive = false;
    public static boolean teamRevealEnabled = true;
    public static int teamRevealIntervalSec = 300;
    public static int teamRevealTicksLeft = 0;
    public static boolean gulagMapBuilt = false;
    public static int gulagMapX = 0;
    public static int gulagMapY = 70;
    public static int gulagMapZ = 0;
    public static boolean gulagEnabled = true;
    public static boolean gulagCustomCoords = false;
    public static boolean gulagCustomBuilding = false;
    public static boolean gulagAutoSurfaceY = true;
    public static double gulagBossMaxHp = 120.0D;
    public static boolean gulagBossInfiniteHp = false;

    // Авто-спавн станций покупок и ящиков лута (примитивные массивы — 0 аллокаций в кадр!)
    public static boolean lootAutoSpawn = true;
    public static int lootBuyStationCount = 4;
    public static int lootSupplyBoxCount = 24;
    public static int lootLegendaryPct = 20;
    public static int[] lootShopXs = new int[0];
    public static int[] lootShopZs = new int[0];
    public static int[] lootBoxXs = new int[0];
    public static int[] lootBoxZs = new int[0];
    public static boolean[] lootBoxLeg = new boolean[0];

    public static void updateLootMap(boolean autoSpawn, int shopCnt, int boxCnt, int legPct,
                                     int[] sx, int[] sz, int[] bx, int[] bz, boolean[] bLeg) {
        lootAutoSpawn = autoSpawn;
        lootBuyStationCount = shopCnt;
        lootSupplyBoxCount = boxCnt;
        lootLegendaryPct = legPct;
        lootShopXs = sx;
        lootShopZs = sz;
        lootBoxXs = bx;
        lootBoxZs = bz;
        lootBoxLeg = bLeg;
    }

    public static boolean isPointInsideGulag(double x, double y, double z) {
        if (gulagState != GulagManager.GSTATE_NONE) {
            double dx = Math.abs(x - gulagArenaX);
            double dz = Math.abs(z - gulagArenaZ);
            double dy = y - (gulagArenaY - 1.0);
            if (dx <= 16.0 && dz <= 32.0 && dy >= -3.0 && dy <= 20.0) return true;
        }
        if (!gulagMapBuilt && !gulagCustomCoords) return false;
        double dx = Math.abs(x - (gulagMapX + 0.5));
        double dz = Math.abs(z - (gulagMapZ + 0.5));
        double dy = y - gulagMapY;
        return dx <= 16.0 && dz <= 32.0 && dy >= -3.0 && dy <= 20.0;
    }

    public static boolean isLocalPlayerInGulagSafeZone(Player p) {
        if (p == null) return false;
        if (gulagState != GulagManager.GSTATE_NONE) return true;
        return isPointInsideGulag(p.getX(), p.getY(), p.getZ());
    }
    public static final List<TeamRevealMarker> TEAM_REVEAL_MARKERS = new ArrayList<>();

    public static final Map<UUID, Integer> PLAYER_TEAMS = new HashMap<>();
    public static final Map<UUID, String> PLAYER_NAMES = new HashMap<>();
    public static final Map<UUID, Integer> PLAYER_LIVES = new HashMap<>();
    public static final Map<UUID, Integer> PLAYER_KILLS = new HashMap<>();
    public static final Set<UUID> ELIMINATED_SPECTATORS = new HashSet<>();

    // Плавное состояние газовой зоны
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
    public static boolean zoneFinished = false;
    public static int zoneTimerTicks = 0;
    public static int zoneMaxTicks = 1;
    public static float zoneBaseDamage = 1.0F;

    public static final int GAS_MASK_ANIM_MAX = 14;
    public static int gasMaskAnimTicks = 0;
    public static boolean gasMaskPuttingOn = true;

    public static int localArmorPoints = 0;
    public static int localUavTicks = 0;
    public static int localSelfRevivesLeft = WarzonePlayerData.MAX_SELF_REVIVES_PER_ROUND;
    public static int localBuybacksLeft = 2;
    public static final List<UavContact> UAV_CONTACTS = new ArrayList<>();

    private static final Set<Integer> DOWNED_PLAYERS = new HashSet<>();
    private static final Set<Integer> SELF_REVIVING_PLAYERS = new HashSet<>();
    public static boolean localDowned = false;
    public static int localBleedoutTicks = 0;
    public static int localReviveTicks = 0;
    public static boolean localSelfReviving = false;
    public static boolean localBeingRevivedByAlly = false;

    public static boolean revivingAllyActive = false;
    public static String revivingAllyName = "";
    public static int revivingAllyTicks = 0;

    // Состояние ГУЛАГа и плавной интро-катсцены
    public static int gulagState = GulagManager.GSTATE_NONE;
    public static int gulagTimerTicks = 0;
    public static int gulagMaxTicks = 1;
    public static float gulagIntroElapsed = 0.0F;
    public static double gulagArenaX = 0.0, gulagArenaY = 0.0, gulagArenaZ = 0.0;
    public static boolean gulagSideA = true;
    public static boolean gulagBossMode = false;
    public static float gulagFlagProgress = 0.0F;
    public static String gulagOpponentName = "";
    public static String gulagWeaponLabel = "";

    public static void updateGulagState(int state, int timerTicks, int maxTicks,
                                        double ax, double ay, double az,
                                        boolean sideA, boolean bossMode, float flagProg,
                                        String oppName, String weaponLabel) {
        if (state == GulagManager.GSTATE_INTRO && gulagState != GulagManager.GSTATE_INTRO) {
            gulagIntroElapsed = 0.0F;
        gulagMapBuilt = false;
        }
        gulagState = state;
        gulagTimerTicks = timerTicks;
        gulagMaxTicks = Math.max(1, maxTicks);
        gulagArenaX = ax; gulagArenaY = ay; gulagArenaZ = az;
        gulagSideA = sideA;
        gulagBossMode = bossMode;
        gulagFlagProgress = flagProg;
        gulagOpponentName = oppName;
        gulagWeaponLabel = weaponLabel;
    }

    public static void setPlayerState(int playerId, int state) {
        if (state == DropManager.STATE_NONE) PLAYER_STATES.remove(playerId);
        else PLAYER_STATES.put(playerId, state);
    }

    public static int getPlayerState(int playerId) { return PLAYER_STATES.getOrDefault(playerId, DropManager.STATE_NONE); }

    public static int getLocalState() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? DropManager.STATE_NONE : getPlayerState(mc.player.getId());
    }

    public static void updateTeams(int maxSize, int maxLives, boolean active,
                                   boolean revealEnabled, int revealIntervalSec,
                                   boolean gBuilt, int gX, int gY, int gZ,
                                   boolean gEnabled, boolean gCustomCoords, boolean gCustomBuild, boolean gAutoY,
                                   double gBossHp, boolean gBossInf,
                                   Map<UUID, Integer> teams, Map<UUID, String> names,
                                   Map<UUID, Integer> lives, Map<UUID, Integer> kills, Set<UUID> spectators) {
        maxTeamSize = maxSize;
        maxLivesPerPlayer = maxLives;
        matchActive = active;
        teamRevealEnabled = revealEnabled;
        teamRevealIntervalSec = Math.max(10, revealIntervalSec);
        gulagMapBuilt = gBuilt;
        gulagMapX = gX;
        gulagMapY = gY;
        gulagMapZ = gZ;
        gulagEnabled = gEnabled;
        gulagCustomCoords = gCustomCoords;
        gulagCustomBuilding = gCustomBuild;
        gulagAutoSurfaceY = gAutoY;
        gulagBossMaxHp = gBossHp;
        gulagBossInfiniteHp = gBossInf;
        PLAYER_TEAMS.clear(); PLAYER_TEAMS.putAll(teams);
        PLAYER_NAMES.clear(); PLAYER_NAMES.putAll(names);
        PLAYER_LIVES.clear(); PLAYER_LIVES.putAll(lives);
        PLAYER_KILLS.clear(); PLAYER_KILLS.putAll(kills);
        ELIMINATED_SPECTATORS.clear(); ELIMINATED_SPECTATORS.addAll(spectators);
    }

    public static void updateTeamReveal(int ticksLeft, List<UUID> uuids, List<Float> xs, List<Float> ys, List<Float> zs, List<Integer> teams) {
        teamRevealTicksLeft = Math.max(0, ticksLeft);
        TEAM_REVEAL_MARKERS.clear();
        if (teamRevealTicksLeft > 0) {
            for (int i = 0; i < uuids.size(); i++) {
                TEAM_REVEAL_MARKERS.add(new TeamRevealMarker(uuids.get(i), xs.get(i), ys.get(i), zs.get(i), teams.get(i)));
            }
        }
    }

    public static int getPlayerTeam(UUID uuid) { return PLAYER_TEAMS.getOrDefault(uuid, 0); }
    public static int getPlayerLives(UUID uuid) { return PLAYER_LIVES.getOrDefault(uuid, maxLivesPerPlayer); }
    public static int getPlayerKills(UUID uuid) { return PLAYER_KILLS.getOrDefault(uuid, 0); }
    public static boolean isEliminatedSpectator(UUID uuid) { return ELIMINATED_SPECTATORS.contains(uuid); }

    public static boolean isTeammateOfLocal(Player other) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || other == null) return false;
        if (mc.player.getUUID().equals(other.getUUID())) return true;
        int myT = getPlayerTeam(mc.player.getUUID());
        int otherT = getPlayerTeam(other.getUUID());
        return myT > 0 && myT == otherT;
    }

    public static boolean canLocalRevivePlayer(Player other) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || other == null || mc.player.getUUID().equals(other.getUUID())) return false;
        int myT = getPlayerTeam(mc.player.getUUID());
        int otherT = getPlayerTeam(other.getUUID());
        if (myT > 0 || otherT > 0) return myT > 0 && myT == otherT;
        return true;
    }

    public static void updateGasZone(boolean active, double cx, double cz,
                                     float curR, float startR, float tgtR,
                                     int stage, int totalStages, boolean shrinking, boolean finished,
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
        zoneFinished = finished;
        zoneTimerTicks = timerTicks;
        zoneMaxTicks = Math.max(1, maxTicks);
        zoneBaseDamage = baseDamage;

        if (finished) {
            zoneCurrentRadius = curR;
            prevZoneRadius = curR;
        } else if (firstActivation || Math.abs(zoneCurrentRadius - curR) > 8.0F) {
            zoneCurrentRadius = curR;
            prevZoneRadius = curR;
        } else {
            zoneCurrentRadius = Mth.lerp(0.35F, zoneCurrentRadius, curR);
        }
    }

    public static float getInterpolatedZoneRadius(float partialTick) {
        if (zoneFinished) return zoneCurrentRadius;
        return Mth.lerp(partialTick, prevZoneRadius, zoneCurrentRadius);
    }

    public static void triggerGasMaskAnim(boolean puttingOn) {
        gasMaskPuttingOn = puttingOn;
        gasMaskAnimTicks = GAS_MASK_ANIM_MAX;
    }

    public static void updateDownedState(int playerId, boolean downed, int bleedoutTicks,
                                         int reviveTicks, boolean selfReviving, boolean beingRevivedByAlly) {
        if (downed) DOWNED_PLAYERS.add(playerId);
        else DOWNED_PLAYERS.remove(playerId);

        if (downed && selfReviving) SELF_REVIVING_PLAYERS.add(playerId);
        else SELF_REVIVING_PLAYERS.remove(playerId);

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
            localSelfReviving = selfReviving;
            localBeingRevivedByAlly = beingRevivedByAlly;
        }
    }

    public static void updateRevivingAllyHud(boolean active, String targetName, int ticks) {
        revivingAllyActive = active;
        revivingAllyName = targetName;
        revivingAllyTicks = ticks;
    }

    public static boolean isPlayerDowned(int playerId) { return DOWNED_PLAYERS.contains(playerId); }
    public static boolean isPlayerSelfReviving(int playerId) { return SELF_REVIVING_PLAYERS.contains(playerId); }

    public static void updatePlayerWarzoneHud(int armorPoints, int uavTicks, int selfRevivesLeft, int buybacksLeft) {
        localArmorPoints = armorPoints;
        localUavTicks = uavTicks;
        localSelfRevivesLeft = Math.max(0, selfRevivesLeft);
        localBuybacksLeft = Math.max(0, buybacksLeft);
        if (uavTicks <= 0) UAV_CONTACTS.clear();
    }

    public static boolean isLateGasPhase() {
        if (!zoneActive) return false;
        if (zoneFinished) return true;
        return zoneTotalStages >= 2 && zoneStage >= zoneTotalStages - 1;
    }

    public static int getAliveTeamsCount() {
        Set<String> groups = new HashSet<>();
        for (UUID uid : PLAYER_NAMES.keySet()) {
            if (ELIMINATED_SPECTATORS.contains(uid)) continue;
            int tid = getPlayerTeam(uid);
            groups.add(tid > 0 ? ("T" + tid) : ("S" + uid));
        }
        if (groups.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                for (Player p : mc.level.players()) {
                    if (p.isSpectator() || ELIMINATED_SPECTATORS.contains(p.getUUID())) continue;
                    int tid = getPlayerTeam(p.getUUID());
                    groups.add(tid > 0 ? ("T" + tid) : ("S" + p.getUUID()));
                }
            }
        }
        return groups.size();
    }

    public static void updateUavContacts(List<Float> relX, List<Float> relZ, List<Boolean> isPlayer) {
        UAV_CONTACTS.clear();
        for (int i = 0; i < relX.size(); i++) UAV_CONTACTS.add(new UavContact(relX.get(i), relZ.get(i), isPlayer.get(i)));
    }

    public static void tickClient() {
        if (localUavTicks > 0) localUavTicks--;
        if (gasMaskAnimTicks > 0) gasMaskAnimTicks--;
        if (gulagState != GulagManager.GSTATE_NONE) {
            if (gulagTimerTicks > 0) gulagTimerTicks--;
            if (gulagState == GulagManager.GSTATE_INTRO) gulagIntroElapsed += 1.0F;
        }

        if (teamRevealTicksLeft > 0) {
            teamRevealTicksLeft--;
            if (teamRevealTicksLeft <= 0) TEAM_REVEAL_MARKERS.clear();
        }

        prevZoneRadius = zoneCurrentRadius;
        if (zoneActive && !zoneFinished) {
            if (zoneTimerTicks > 0) zoneTimerTicks--;
            if (zoneShrinking && zoneMaxTicks > 0) {
                float step = (zoneStartRadius - zoneTargetRadius) / (float) zoneMaxTicks;
                zoneCurrentRadius = Math.max(zoneTargetRadius, zoneCurrentRadius - Math.max(0.0F, step));
            }
        }

        if (localDowned) {
            if (localSelfReviving || localBeingRevivedByAlly) {
                localReviveTicks = Math.min(WarzonePlayerData.SELF_REVIVE_NEEDED_TICKS, localReviveTicks + 1);
            } else if (localBleedoutTicks > 0) {
                localBleedoutTicks--;
            }
        }

        if (revivingAllyActive) {
            revivingAllyTicks = Math.min(WarzonePlayerData.ALLY_REVIVE_NEEDED_TICKS, revivingAllyTicks + 1);
        }

    }

    public static void reset() {
        PLAYER_STATES.clear();
        PLAYER_TEAMS.clear();
        PLAYER_NAMES.clear();
        PLAYER_LIVES.clear();
        PLAYER_KILLS.clear();
        ELIMINATED_SPECTATORS.clear();
        TEAM_REVEAL_MARKERS.clear();
        teamRevealTicksLeft = 0;
        matchActive = false;
        zoneActive = false;
        zoneFinished = false;
        gasMaskAnimTicks = 0;
        localArmorPoints = 0;
        localUavTicks = 0;
        localSelfRevivesLeft = WarzonePlayerData.MAX_SELF_REVIVES_PER_ROUND;
        localBuybacksLeft = 2;
        UAV_CONTACTS.clear();
        DOWNED_PLAYERS.clear();
        SELF_REVIVING_PLAYERS.clear();
        localDowned = false;
        localBleedoutTicks = 0;
        localReviveTicks = 0;
        localSelfReviving = false;
        localBeingRevivedByAlly = false;
        revivingAllyActive = false;
        revivingAllyTicks = 0;
        gulagState = GulagManager.GSTATE_NONE;
        gulagTimerTicks = 0;
        gulagIntroElapsed = 0.0F;
        gulagMapBuilt = false;
        lootShopXs = new int[0];
        lootShopZs = new int[0];
        lootBoxXs = new int[0];
        lootBoxZs = new int[0];
        lootBoxLeg = new boolean[0];
    }
}
