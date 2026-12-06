package com.warzone.drop.data;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.entity.ExtractionHeliEntity;
import com.warzone.drop.entity.ModEntities;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.SyncTeamsS2CPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Система команд Warzone (1..4 игрока в команде, до 10 команд) + отслеживание победы в матче:
 * - Когда остаётся лишь 1 живая команда (или 1 живой игрок), запускается катсцена победы с вертолётом эвакуации!
 * - Синхронизирует состав команд клиентам, чтобы скрывать чужие никнеймы и показывать только союзников.
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class TeamManager {
    public static final int MAX_TEAMS = 10;

    public static final ChatFormatting[] TEAM_FORMATS = {
            ChatFormatting.WHITE,
            ChatFormatting.AQUA,
            ChatFormatting.GREEN,
            ChatFormatting.GOLD,
            ChatFormatting.LIGHT_PURPLE,
            ChatFormatting.YELLOW,
            ChatFormatting.RED,
            ChatFormatting.BLUE,
            ChatFormatting.DARK_AQUA,
            ChatFormatting.DARK_GREEN,
            ChatFormatting.DARK_PURPLE
    };

    public static final int[] TEAM_RGB = {
            0xFFFFFF,
            0x38E8FF, // 1
            0x44F06A, // 2
            0xFFB830, // 3
            0xE864FF, // 4
            0xF8F048, // 5
            0xFF4A4A, // 6
            0x5288FF, // 7
            0x28B8A8, // 8
            0x78C838, // 9
            0xB858FF  // 10
    };

    public static int maxTeamSize = 4; // 1..4 игрока в команде
    public static boolean friendlyFire = false;

    // UUID -> номер команды (0 = без команды / соло, 1..10 = команда)
    private static final Map<UUID, Integer> PLAYER_TEAMS = new HashMap<>();

    // Состояние активного матча Королевской Битвы
    private static boolean matchActive = false;
    private static boolean victoryTriggered = false;
    private static int initialGroupCount = 0;
    private static final Set<UUID> ALIVE_PARTICIPANTS = new HashSet<>();

    public static int getTeam(UUID uuid) {
        return PLAYER_TEAMS.getOrDefault(uuid, 0);
    }

    public static boolean areTeammates(Player a, Player b) {
        if (a == null || b == null) return false;
        if (a.getUUID().equals(b.getUUID())) return true;
        int ta = getTeam(a.getUUID());
        int tb = getTeam(b.getUUID());
        return ta > 0 && ta == tb;
    }

    public static boolean canReviveEachOther(Player reviver, Player downed) {
        if (reviver.getUUID().equals(downed.getUUID())) return false;
        int ta = getTeam(reviver.getUUID());
        int tb = getTeam(downed.getUUID());
        // Если команды назначены — поднимать можно ТОЛЬКО своего союзника!
        if (ta > 0 || tb > 0) {
            return ta > 0 && ta == tb;
        }
        // Если никто не делился на команды (тест с другом) — разрешаем поднять
        return true;
    }

    public static void setMaxTeamSize(ServerLevel level, int size) {
        maxTeamSize = Mth.clamp(size, 1, 4);
        broadcastTeams(level);
    }

    public static void setFriendlyFire(ServerLevel level, boolean ff) {
        friendlyFire = ff;
        broadcastTeams(level);
    }

    public static void joinTeam(ServerPlayer player, int teamId) {
        if (teamId <= 0 || teamId > MAX_TEAMS) {
            PLAYER_TEAMS.remove(player.getUUID());
            player.displayClientMessage(Component.literal("§7[КОМАНДЫ] Вы вышли из команды (Соло)."), true);
            broadcastTeams(player.serverLevel());
            return;
        }

        // Проверяем лимит maxTeamSize (1..4)
        int currentCount = 0;
        for (Map.Entry<UUID, Integer> e : PLAYER_TEAMS.entrySet()) {
            if (e.getValue() == teamId && !e.getKey().equals(player.getUUID())) {
                currentCount++;
            }
        }
        if (currentCount >= maxTeamSize) {
            player.displayClientMessage(Component.literal(
                    "§c[КОМАНДЫ] Команда #" + teamId + " заполнена (макс. " + maxTeamSize + " чел.)!"), true);
            return;
        }

        PLAYER_TEAMS.put(player.getUUID(), teamId);
        player.displayClientMessage(Component.literal("§a[КОМАНДЫ] §fВы вступили в "
                + TEAM_FORMATS[teamId] + "Команду #" + teamId), true);
        broadcastTeams(player.serverLevel());
    }

    public static void autoAssignAll(ServerLevel level) {
        PLAYER_TEAMS.clear();
        List<ServerPlayer> all = new ArrayList<>(level.players());
        Collections.shuffle(all);

        int team = 1;
        int inCurrent = 0;
        for (ServerPlayer sp : all) {
            if (team > MAX_TEAMS) break;
            PLAYER_TEAMS.put(sp.getUUID(), team);
            sp.displayClientMessage(Component.literal("§a[АВТО-РАСПРЕДЕЛЕНИЕ] §fВаша команда: "
                    + TEAM_FORMATS[team] + "Команда #" + team), true);
            inCurrent++;
            if (inCurrent >= maxTeamSize) {
                inCurrent = 0;
                team++;
            }
        }
        broadcastTeams(level);
    }

    public static void clearAllTeams(ServerLevel level) {
        PLAYER_TEAMS.clear();
        broadcastTeams(level);
    }

    public static void startMatch(ServerLevel level, List<ServerPlayer> participants) {
        ALIVE_PARTICIPANTS.clear();
        for (ServerPlayer sp : participants) {
            ALIVE_PARTICIPANTS.add(sp.getUUID());
        }
        initialGroupCount = countActiveGroups(level);
        matchActive = true;
        victoryTriggered = false;
        broadcastTeams(level);
    }

    public static void endMatch() {
        matchActive = false;
        victoryTriggered = false;
        ALIVE_PARTICIPANTS.clear();
        initialGroupCount = 0;
    }

    public static void onPlayerEliminated(ServerPlayer eliminated) {
        if (!matchActive || victoryTriggered) return;
        ALIVE_PARTICIPANTS.remove(eliminated.getUUID());
        checkVictoryCondition(eliminated.serverLevel());
    }

    private static int countActiveGroups(ServerLevel level) {
        Set<String> groups = new HashSet<>();
        for (UUID uid : ALIVE_PARTICIPANTS) {
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(uid);
            if (sp == null || !sp.isAlive() || sp.isSpectator()) continue;
            int t = getTeam(uid);
            groups.add(t > 0 ? ("T" + t) : ("S" + uid));
        }
        return groups.size();
    }

    public static void checkVictoryCondition(ServerLevel level) {
        if (!matchActive || victoryTriggered) return;
        // Для автоматической победы нужно, чтобы в матче стартовало хотя бы 2 игрока/команды,
        // и в живых осталась ровно 1 команда (или 1 последний выживший игрок)!
        if (initialGroupCount < 2) return;

        Map<String, List<ServerPlayer>> aliveByGroup = new HashMap<>();
        for (UUID uid : ALIVE_PARTICIPANTS) {
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(uid);
            if (sp == null || !sp.isAlive() || sp.isSpectator()) continue;
            int t = getTeam(uid);
            String key = t > 0 ? ("T" + t) : ("S" + uid);
            aliveByGroup.computeIfAbsent(key, k -> new ArrayList<>()).add(sp);
        }

        if (aliveByGroup.size() == 1) {
            List<ServerPlayer> winners = aliveByGroup.values().iterator().next();
            triggerVictoryExtraction(level, winners);
        }
    }

    /**
     * Запускает катсцену победы с 3D вертолётом эвакуации для победившего игрока или всей команды победителей!
     */
    public static void triggerVictoryExtraction(ServerLevel level, List<ServerPlayer> winners) {
        if (winners.isEmpty()) return;
        victoryTriggered = true;

        // Поднимаем нокнутых союзников из победившей команды перед эвакуацией
        for (ServerPlayer sp : winners) {
            if (WarzonePlayerData.isDowned(sp)) {
                WarzonePlayerData.forceReviveForVictory(sp);
            }
        }

        ServerPlayer leader = winners.get(0);
        int winTeam = getTeam(leader.getUUID());
        String label = (winTeam > 0 && winners.size() > 1)
                ? ("КОМАНДА #" + winTeam)
                : leader.getDisplayName().getString();

        double gx = leader.getX();
        double gz = leader.getZ();
        int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(gx), Mth.floor(gz));
        double gy = Math.max(leader.getY(), surfY);

        ExtractionHeliEntity heli = ModEntities.EXTRACTION_HELI.get().create(level);
        if (heli != null) {
            heli.configure(new Vec3(gx, gy, gz), leader.getYRot(), winners, label);
            level.addFreshEntity(heli);
        }
    }

    public static void broadcastTeams(ServerLevel level) {
        SyncTeamsS2CPacket pkt = new SyncTeamsS2CPacket(maxTeamSize, friendlyFire, PLAYER_TEAMS);
        for (ServerPlayer sp : level.players()) {
            ModMessages.sendToPlayer(pkt, sp);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (friendlyFire) return;
        if (event.getEntity() instanceof ServerPlayer victim
                && event.getSource().getEntity() instanceof ServerPlayer attacker
                && !victim.getUUID().equals(attacker.getUUID())
                && areTeammates(victim, attacker)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ModMessages.sendToPlayer(new SyncTeamsS2CPacket(maxTeamSize, friendlyFire, PLAYER_TEAMS), sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && matchActive) {
            ALIVE_PARTICIPANTS.remove(sp.getUUID());
            checkVictoryCondition(sp.serverLevel());
        }
    }
}
