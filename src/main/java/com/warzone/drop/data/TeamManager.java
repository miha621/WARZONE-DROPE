package com.warzone.drop.data;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.entity.ExtractionHeliEntity;
import com.warzone.drop.entity.ModEntities;
import com.warzone.drop.item.ModItems;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.SyncTeamRevealS2CPacket;
import com.warzone.drop.network.SyncTeamsS2CPacket;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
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
 * Полный менеджер команд, жизней, ГУЛАГа, подсветки команд и победы (Warzone v2.9.0):
 * - Урон и поломка брони от союзников полностью заблокированы.
 * - При потере последней жизни в чат пишется «Игрок <ник> в гулаге!», а выбывший наблюдает за напарником от 1-го лица!
 * - Периодическая подсветка всех игроков цветом их команды на всю карту на 5 секунд (настраиваемый интервал, по умолчанию 5 мин)!
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class TeamManager {
    public static final int MAX_TEAMS = 10;
    public static final int MAX_TEAM_BUYBACKS = 2; // Лимит возрождений союзников за раунд на команду
    public static final int TEAM_REVEAL_DURATION_TICKS = 100; // 5 секунд подсветки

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

    public static int maxTeamSize = 4;
    public static int maxLivesPerPlayer = 5;

    // Периодическая подсветка всех команд цветом команды на всю карту на 5 секунд
    public static boolean teamRevealEnabled = true;
    public static int teamRevealIntervalSeconds = 300; // 5 минут по умолчанию
    private static int teamRevealCooldownTicks = 300 * 20;
    private static int teamRevealActiveTicks = 0;
    private static ServerLevel activeMatchLevel = null;

    private static final Map<UUID, Integer> PLAYER_TEAMS = new HashMap<>();
    private static final Map<UUID, String> PLAYER_NAMES = new HashMap<>();
    private static final Map<UUID, Integer> PLAYER_LIVES = new HashMap<>();
    private static final Map<UUID, Integer> PLAYER_KILLS = new HashMap<>();
    private static final Set<UUID> ELIMINATED_SPECTATORS = new HashSet<>();
    private static final Map<Integer, Integer> TEAM_BUYBACKS_USED = new HashMap<>();

    private static boolean matchActive = false;
    private static boolean victoryTriggered = false;
    private static int initialGroupCount = 0;
    private static final Set<UUID> MATCH_PARTICIPANTS = new HashSet<>();

    public static boolean isMatchActive() { return matchActive; }
    public static int getTeam(UUID uuid) { return PLAYER_TEAMS.getOrDefault(uuid, 0); }
    public static int getLives(UUID uuid) { return PLAYER_LIVES.getOrDefault(uuid, maxLivesPerPlayer); }
    public static int getKills(UUID uuid) { return PLAYER_KILLS.getOrDefault(uuid, 0); }
    public static boolean isEliminatedSpectator(UUID uuid) { return ELIMINATED_SPECTATORS.contains(uuid); }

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
        if (ta > 0 || tb > 0) return ta > 0 && ta == tb;
        return true;
    }

    public static Player getAttackerPlayer(DamageSource source) {
        if (source == null) return null;
        Entity e = source.getEntity();
        if (e instanceof Player p) return p;
        Entity direct = source.getDirectEntity();
        if (direct instanceof Player p) return p;
        if (direct instanceof Projectile proj && proj.getOwner() instanceof Player p) return p;
        return null;
    }

    public static boolean isFriendlyDamage(Player victim, DamageSource source) {
        Player attacker = getAttackerPlayer(source);
        if (attacker == null || attacker.getUUID().equals(victim.getUUID())) return false;
        return areTeammates(victim, attacker);
    }

    public static void setMaxTeamSize(ServerLevel level, int size) {
        maxTeamSize = Mth.clamp(size, 1, 4);
        broadcastTeams(level);
    }

    public static void setMaxLivesPerPlayer(ServerLevel level, int lives) {
        maxLivesPerPlayer = Math.max(1, lives);
        if (!matchActive) {
            for (ServerPlayer sp : level.players()) {
                PLAYER_LIVES.put(sp.getUUID(), maxLivesPerPlayer);
            }
        }
        broadcastTeams(level);
    }

    public static void setTeamRevealEnabled(ServerLevel level, boolean enabled) {
        teamRevealEnabled = enabled;
        activeMatchLevel = level;
        teamRevealCooldownTicks = teamRevealIntervalSeconds * 20;
        if (!enabled) teamRevealActiveTicks = 0;
        broadcastTeams(level);
    }

    public static void setTeamRevealInterval(ServerLevel level, int seconds) {
        teamRevealIntervalSeconds = Math.max(10, seconds);
        activeMatchLevel = level;
        teamRevealCooldownTicks = teamRevealIntervalSeconds * 20;
        broadcastTeams(level);
    }

    public static void syncScoreboardColor(ServerLevel level, ServerPlayer player, int teamId) {
        ServerScoreboard sb = level.getScoreboard();
        String name = player.getScoreboardName();
        PlayerTeam existing = sb.getPlayersTeam(name);
        int safeTid = (teamId >= 1 && teamId <= MAX_TEAMS) ? teamId : 0;
        String key = "wz_t" + safeTid;
        PlayerTeam pt = sb.getPlayerTeam(key);
        if (pt == null) {
            pt = sb.addPlayerTeam(key);
        }
        pt.setColor(TEAM_FORMATS[safeTid]);
        pt.setNameTagVisibility(Team.Visibility.NEVER);
        if (existing != pt) {
            sb.addPlayerToTeam(name, pt);
        }
    }

    public static void triggerTeamRevealNow(ServerLevel level) {
        if (level == null) return;
        activeMatchLevel = level;
        teamRevealActiveTicks = TEAM_REVEAL_DURATION_TICKS;
        teamRevealCooldownTicks = teamRevealIntervalSeconds * 20;

        // Подсвечиваем ТОЛЬКО саму 3D-модель каждого игрока цветом его команды (без небесных лучей!)
        for (ServerPlayer sp : level.players()) {
            if (!sp.isAlive() || sp.isSpectator()) continue;
            int tid = getTeam(sp.getUUID());
            syncScoreboardColor(level, sp, tid);
            sp.addEffect(new MobEffectInstance(MobEffects.GLOWING, TEAM_REVEAL_DURATION_TICKS, 0, false, false, false));
        }

        // Один лёгкий пакет-уведомление вместо спама координат каждые 4 тика (0% лишней нагрузки на сеть!)
        SyncTeamRevealS2CPacket pkt = new SyncTeamRevealS2CPacket(
                teamRevealActiveTicks, Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
        for (ServerPlayer sp : level.players()) {
            ModMessages.sendToPlayer(pkt, sp);
            sp.playNotifySound(ModSounds.UAV_ONLINE.get(), SoundSource.AMBIENT, 0.9F, 1.25F);
            sp.displayClientMessage(Component.literal("§e[ПОДСВЕТКА ИГРОКОВ] §fМодели игроков подсвечены цветом команд на 5с!"), true);
        }
    }

    public static void joinTeam(ServerPlayer player, int teamId) {
        activeMatchLevel = player.serverLevel();
        PLAYER_NAMES.put(player.getUUID(), player.getGameProfile().getName());
        if (teamId <= 0 || teamId > MAX_TEAMS) {
            PLAYER_TEAMS.remove(player.getUUID());
            syncScoreboardColor(player.serverLevel(), player, 0);
            player.displayClientMessage(Component.literal("§7[КОМАНДЫ] Вы вышли из команды (Соло)."), true);
            broadcastTeams(player.serverLevel());
            return;
        }

        int currentCount = 0;
        for (Map.Entry<UUID, Integer> e : PLAYER_TEAMS.entrySet()) {
            if (e.getValue() == teamId && !e.getKey().equals(player.getUUID())) currentCount++;
        }
        if (currentCount >= maxTeamSize) {
            player.displayClientMessage(Component.literal(
                    "§c[КОМАНДЫ] Команда #" + teamId + " заполнена (макс. " + maxTeamSize + " чел.)!"), true);
            return;
        }

        PLAYER_TEAMS.put(player.getUUID(), teamId);
        syncScoreboardColor(player.serverLevel(), player, teamId);
        if (!PLAYER_LIVES.containsKey(player.getUUID())) {
            PLAYER_LIVES.put(player.getUUID(), maxLivesPerPlayer);
        }
        player.displayClientMessage(Component.literal("§a[КОМАНДЫ] §fВы вступили в "
                + TEAM_FORMATS[teamId] + "Команду #" + teamId), true);
        broadcastTeams(player.serverLevel());
    }

    public static void autoAssignAll(ServerLevel level) {
        activeMatchLevel = level;
        PLAYER_TEAMS.clear();
        List<ServerPlayer> all = new ArrayList<>(level.players());
        Collections.shuffle(all);

        int team = 1;
        int inCurrent = 0;
        for (ServerPlayer sp : all) {
            if (team > MAX_TEAMS) break;
            PLAYER_NAMES.put(sp.getUUID(), sp.getGameProfile().getName());
            PLAYER_TEAMS.put(sp.getUUID(), team);
            PLAYER_LIVES.put(sp.getUUID(), maxLivesPerPlayer);
            syncScoreboardColor(level, sp, team);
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
        for (ServerPlayer sp : level.players()) {
            syncScoreboardColor(level, sp, 0);
        }
        broadcastTeams(level);
    }

    public static void startMatch(ServerLevel level, List<ServerPlayer> participants) {
        activeMatchLevel = level;
        double gCenterX = GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterX
                : (participants.isEmpty() ? 0.0 : participants.get(0).getX());
        double gCenterZ = GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterZ
                : (participants.isEmpty() ? 0.0 : participants.get(0).getZ());
        GulagManager.spawnArenaForMatch(level, gCenterX, gCenterZ, GasZoneManager.cfgStartRadius);
        if (LootSpawnManager.autoSpawnOnMatchStart) {
            LootSpawnManager.spawnLootAndShopsInZone(level, gCenterX, gCenterZ, GasZoneManager.cfgStartRadius, null);
        }
        MATCH_PARTICIPANTS.clear();
        ELIMINATED_SPECTATORS.clear();
        TEAM_BUYBACKS_USED.clear();
        WarzonePlayerData.resetMatchQuotas();
        TEAM_BUYBACKS_USED.clear();
        WarzonePlayerData.resetMatchQuotas();
        PLAYER_KILLS.clear();
        PLAYER_LIVES.clear();
        teamRevealCooldownTicks = teamRevealIntervalSeconds * 20;
        teamRevealActiveTicks = 0;

        for (ServerPlayer sp : participants) {
            UUID uid = sp.getUUID();
            PLAYER_NAMES.put(uid, sp.getGameProfile().getName());
            MATCH_PARTICIPANTS.add(uid);
            PLAYER_LIVES.put(uid, maxLivesPerPlayer);
            PLAYER_KILLS.put(uid, 0);
            syncScoreboardColor(level, sp, getTeam(uid));
            if (sp.isSpectator()) {
                sp.setGameMode(GameType.SURVIVAL);
                sp.setCamera(sp);
            }
        }
        initialGroupCount = countActiveGroups(level);
        matchActive = true;
        victoryTriggered = false;
        broadcastTeams(level);
        for (ServerPlayer sp : level.players()) WarzonePlayerData.syncHud(sp);
    }

    public static void endMatch(ServerLevel level) {
        if (level != null) {
            for (UUID uid : new ArrayList<>(ELIMINATED_SPECTATORS)) {
                ServerPlayer sp = level.getServer().getPlayerList().getPlayer(uid);
                if (sp != null && sp.isSpectator()) {
                    sp.setGameMode(GameType.SURVIVAL);
                    sp.setCamera(sp);
                }
            }
        }
        if (level != null) GulagManager.forceStopAll(level);
        matchActive = false;
        victoryTriggered = false;
        teamRevealActiveTicks = 0;
        GulagManager.resetForNewMatch();
        MATCH_PARTICIPANTS.clear();
        ELIMINATED_SPECTATORS.clear();
        TEAM_BUYBACKS_USED.clear();
        WarzonePlayerData.resetMatchQuotas();
        initialGroupCount = 0;
        if (level != null) {
            broadcastTeams(level);
            for (ServerPlayer sp : level.players()) WarzonePlayerData.syncHud(sp);
        }
    }

    public static void giveCash(ServerPlayer player, int stacks) {
        if (player == null || stacks <= 0) return;
        ItemStack cash = new ItemStack(ModItems.WARZONE_CASH.get(), stacks);
        if (!player.getInventory().add(cash)) {
            player.drop(cash, false);
        }
    }

    private static void dropHalfCash(ServerPlayer victim) {
        if (victim == null) return;
        int totalCash = 0;
        for (int i = 0; i < victim.getInventory().getContainerSize(); i++) {
            ItemStack st = victim.getInventory().getItem(i);
            if (st.is(ModItems.WARZONE_CASH.get())) totalCash += st.getCount();
        }
        int toDrop = totalCash / 2;
        if (toDrop <= 0) return;

        int left = toDrop;
        for (int i = 0; i < victim.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack st = victim.getInventory().getItem(i);
            if (st.is(ModItems.WARZONE_CASH.get())) {
                int take = Math.min(left, st.getCount());
                st.shrink(take);
                left -= take;
            }
        }
        ItemEntity drop = new ItemEntity(victim.serverLevel(), victim.getX(), victim.getY() + 0.4, victim.getZ(),
                new ItemStack(ModItems.WARZONE_CASH.get(), toDrop));
        drop.setPickUpDelay(10);
        victim.serverLevel().addFreshEntity(drop);
    }

    public static void recordKill(ServerLevel level, UUID killerId, ServerPlayer victim) {
        if (killerId == null || victim == null) return;
        if (killerId.equals(victim.getUUID())) return;

        int kt = getTeam(killerId);
        int vt = getTeam(victim.getUUID());
        if (kt > 0 && kt == vt) return;

        ServerPlayer killer = level.getServer().getPlayerList().getPlayer(killerId);
        if (killer != null) PLAYER_NAMES.put(killerId, killer.getGameProfile().getName());
        int newKills = PLAYER_KILLS.getOrDefault(killerId, 0) + 1;
        PLAYER_KILLS.put(killerId, newKills);

        if (killer != null) {
            giveCash(killer, 3); // +$300 награда за убийство вражеского игрока!
            killer.playNotifySound(ModSounds.BUY_CONFIRM.get(), SoundSource.PLAYERS, 0.85F, 1.25F);
            killer.displayClientMessage(Component.literal(
                    "§e[☠ УБИЙСТВО] §f" + victim.getGameProfile().getName() + " §a+$300  §7(Киллов: §a" + newKills + "§7)"), true);
        }
        broadcastTeams(level);
    }

    /**
     * Возвращает true, если игрок отправлен прямо в ГУЛАГ без экрана смерти (инвентарь сохранён!).
     */
    public static boolean onPlayerFinalDeath(ServerPlayer dead, UUID killerId) {
        ServerLevel level = dead.serverLevel();
        activeMatchLevel = level;
        PLAYER_NAMES.put(dead.getUUID(), dead.getGameProfile().getName());

        if (killerId != null) {
            recordKill(level, killerId, dead);
        }
        // С убитого игрока выпадает 50% его налички (чтобы победитель мог залутать врага!)
        dropHalfCash(dead);

        if (!matchActive || victoryTriggered) {
            broadcastTeams(level);
            return false;
        }

        UUID uid = dead.getUUID();
        if (!MATCH_PARTICIPANTS.contains(uid)) {
            broadcastTeams(level);
            return false;
        }

        int remaining = Math.max(0, getLives(uid) - 1);
        PLAYER_LIVES.put(uid, remaining);

        if (remaining > 0) {
            dead.displayClientMessage(Component.literal(
                    "§e[ЖИЗНИ] §fОсталось жизней: §a" + remaining + "/" + maxLivesPerPlayer), false);
            broadcastTeams(level);
            checkVictoryCondition(level);
            return false;
        }

        // Жизни закончились (0): если у игрока ещё есть шанс ГУЛАГа -> плавный перенос в ГУЛАГ с сохранением лута!
        if (GulagManager.canEnterGulag(dead) && GulagManager.sendPlayerToGulag(dead)) {
            broadcastTeams(level);
            return true;
        }

        // Шанс ГУЛАГа уже использован или ГУЛАГ закрыт -> Наблюдатель за тиммейтом!
        ELIMINATED_SPECTATORS.add(uid);
        for (ServerPlayer sp : level.players()) {
            sp.displayClientMessage(Component.literal(
                    "§c[ВЫБЫЛ] §fИгрок §e" + dead.getGameProfile().getName() + " §fстал наблюдателем!"), false);
        }
        broadcastTeams(level);
        checkVictoryCondition(level);
        return false;
    }

    public static void grantGulagVictoryLife(ServerLevel level, ServerPlayer winner) {
        UUID uid = winner.getUUID();
        ELIMINATED_SPECTATORS.remove(uid);
        PLAYER_LIVES.put(uid, 1);
        MATCH_PARTICIPANTS.add(uid);
        broadcastTeams(level);
    }

    public static void markGulagEliminatedSpectator(ServerLevel level, ServerPlayer loser) {
        UUID uid = loser.getUUID();
        ELIMINATED_SPECTATORS.add(uid);
        PLAYER_LIVES.put(uid, 0);

        loser.setGameMode(GameType.SPECTATOR);
        ServerPlayer mate = findAliveTeammate(loser);
        if (mate != null) {
            loser.teleportTo(mate.serverLevel(), mate.getX(), mate.getY(), mate.getZ(), mate.getYRot(), mate.getXRot());
            loser.setCamera(mate);
            loser.displayClientMessage(Component.literal(
                    "§c[ГУЛАГ ПРОИГРАН] §fВы наблюдаете за §a" + mate.getGameProfile().getName()
                            + " §fот 1-го лица. Напарник может выкупить вас на Станции покупок!"), false);
        } else {
            loser.displayClientMessage(Component.literal("§c[ГУЛАГ ПРОИГРАН] §7Вы перешли в режим наблюдателя!"), false);
        }

        for (ServerPlayer sp : level.players()) {
            sp.displayClientMessage(Component.literal(
                    "§c[ГУЛАГ] §fИгрок §e" + loser.getGameProfile().getName() + " §fпроиграл ГУЛАГ и стал наблюдателем!"), false);
        }
        broadcastTeams(level);
        checkVictoryCondition(level);
    }

    public static ServerPlayer findAliveTeammate(ServerPlayer player) {
        int myTeam = getTeam(player.getUUID());
        if (myTeam <= 0) return null;
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other.getUUID().equals(player.getUUID())) continue;
            if (getTeam(other.getUUID()) == myTeam && !isEliminatedSpectator(other.getUUID()) && other.isAlive() && !other.isSpectator()) {
                return other;
            }
        }
        return null;
    }

    public static ServerPlayer findEliminatedTeammate(ServerPlayer buyer) {
        int myTeam = getTeam(buyer.getUUID());
        if (myTeam <= 0) return null;
        for (UUID uid : ELIMINATED_SPECTATORS) {
            if (uid.equals(buyer.getUUID())) continue;
            if (getTeam(uid) == myTeam) {
                ServerPlayer target = buyer.serverLevel().getServer().getPlayerList().getPlayer(uid);
                if (target != null) return target;
            }
        }
        return null;
    }

    public static int getRemainingTeamBuybacks(ServerPlayer player) {
        if (player == null) return MAX_TEAM_BUYBACKS;
        int tid = getTeam(player.getUUID());
        int used = TEAM_BUYBACKS_USED.getOrDefault(tid, 0);
        return Math.max(0, MAX_TEAM_BUYBACKS - used);
    }

    public static boolean buyBackTeammate(ServerPlayer buyer, ServerPlayer target) {
        if (target == null || !isEliminatedSpectator(target.getUUID())) return false;
        int teamId = getTeam(buyer.getUUID());
        int used = TEAM_BUYBACKS_USED.getOrDefault(teamId, 0);
        if (used >= MAX_TEAM_BUYBACKS) return false;
        TEAM_BUYBACKS_USED.put(teamId, used + 1);
        ServerLevel level = buyer.serverLevel();

        ELIMINATED_SPECTATORS.remove(target.getUUID());
        PLAYER_LIVES.put(target.getUUID(), 1);
        MATCH_PARTICIPANTS.add(target.getUUID());

        target.setCamera(target);
        target.setGameMode(GameType.SURVIVAL);
        target.setHealth(target.getMaxHealth());
        target.getFoodData().setFoodLevel(20);
        target.removeAllEffects();

        double spawnX = buyer.getX();
        double spawnZ = buyer.getZ();
        if (GasZoneManager.isActive()) {
            double dist = Math.hypot(spawnX - GasZoneManager.getCenterX(), spawnZ - GasZoneManager.getCenterZ());
            if (dist > Math.max(4.0, GasZoneManager.getCurrentRadius() - 8.0)) {
                double[] safe = GasZoneManager.findSafePointInsideZone(level);
                spawnX = safe[0];
                spawnZ = safe[2];
            }
        }
        level.getChunk(Mth.floor(spawnX) >> 4, Mth.floor(spawnZ) >> 4);
        int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(spawnX), Mth.floor(spawnZ));
        double spawnY = Math.min(level.getMaxBuildHeight() - 12.0, Math.max(surfY + 76.0, buyer.getY() + 65.0));

        target.teleportTo(level, spawnX, spawnY, spawnZ, buyer.getYRot(), 15.0F);
        target.setDeltaMovement(0.0, -0.15, 0.0);
        target.hurtMarked = true;
        DropManager.deployAirRespawnWithParachute(target);

        for (ServerPlayer sp : level.players()) {
            sp.displayClientMessage(Component.literal(
                    "§a[ВОЗРОЖДЕНИЕ ИЗ ГУЛАГА] §f" + buyer.getGameProfile().getName()
                            + " выкупил §e" + target.getGameProfile().getName() + " §f— высадка на парашюте!"), false);
        }
        broadcastTeams(level);
        for (ServerPlayer sp : level.players()) {
            if (getTeam(sp.getUUID()) == teamId) WarzonePlayerData.syncHud(sp);
        }
        return true;
    }

    private static int countActiveGroups(ServerLevel level) {
        Set<String> groups = new HashSet<>();
        for (UUID uid : MATCH_PARTICIPANTS) {
            if (ELIMINATED_SPECTATORS.contains(uid)) continue;
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(uid);
            if (sp == null || sp.isSpectator()) continue;
            int t = getTeam(uid);
            groups.add(t > 0 ? ("T" + t) : ("S" + uid));
        }
        return groups.size();
    }

    public static void checkVictoryCondition(ServerLevel level) {
        if (!matchActive || victoryTriggered) return;
        if (initialGroupCount < 2) return;

        Map<String, List<ServerPlayer>> aliveByGroup = new HashMap<>();
        for (UUID uid : MATCH_PARTICIPANTS) {
            if (ELIMINATED_SPECTATORS.contains(uid)) continue;
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(uid);
            if (sp == null || sp.isSpectator()) continue;
            int t = getTeam(uid);
            String key = t > 0 ? ("T" + t) : ("S" + uid);
            aliveByGroup.computeIfAbsent(key, k -> new ArrayList<>()).add(sp);
        }

        if (aliveByGroup.size() == 1) {
            List<ServerPlayer> winners = new ArrayList<>(aliveByGroup.values().iterator().next());
            int winTeam = getTeam(winners.get(0).getUUID());
            if (winTeam > 0) {
                for (UUID uid : MATCH_PARTICIPANTS) {
                    if (getTeam(uid) == winTeam) {
                        ServerPlayer mate = level.getServer().getPlayerList().getPlayer(uid);
                        if (mate != null && !winners.contains(mate)) {
                            ELIMINATED_SPECTATORS.remove(uid);
                            mate.setCamera(mate);
                            mate.setGameMode(GameType.SURVIVAL);
                            mate.teleportTo(level, winners.get(0).getX(), winners.get(0).getY(), winners.get(0).getZ(),
                                    winners.get(0).getYRot(), 0.0F);
                            winners.add(mate);
                        }
                    }
                }
            }
            triggerVictoryExtraction(level, winners);
        }
    }

    public static void triggerVictoryExtraction(ServerLevel level, List<ServerPlayer> winners) {
        if (winners.isEmpty()) return;
        victoryTriggered = true;

        for (ServerPlayer sp : winners) {
            if (WarzonePlayerData.isDowned(sp)) WarzonePlayerData.forceReviveForVictory(sp);
        }

        ServerPlayer leader = winners.get(0);
        int winTeam = getTeam(leader.getUUID());
        String label = (winTeam > 0 && winners.size() > 1)
                ? ("КОМАНДА #" + winTeam)
                : leader.getGameProfile().getName();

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
        for (ServerPlayer sp : level.players()) {
            PLAYER_NAMES.put(sp.getUUID(), sp.getGameProfile().getName());
        }
        SyncTeamsS2CPacket pkt = new SyncTeamsS2CPacket(
                maxTeamSize, maxLivesPerPlayer, matchActive,
                teamRevealEnabled, teamRevealIntervalSeconds,
                GulagManager.isArenaBuiltOnMap(), GulagManager.getArenaMapX(), GulagManager.getArenaMapY(), GulagManager.getArenaMapZ(),
                GulagManager.gulagEnabled, GulagManager.isUsingCustomCoords(), GulagManager.isUsingCustomBuilding(), GulagManager.isAutoSurfaceY(),
                GulagManager.getBossMaxHealth(), GulagManager.isBossInfiniteHealth(),
                PLAYER_TEAMS, PLAYER_NAMES, PLAYER_LIVES, PLAYER_KILLS, ELIMINATED_SPECTATORS
        );
        for (ServerPlayer sp : level.players()) {
            ModMessages.sendToPlayer(pkt, sp);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getTarget() instanceof Player victim && areTeammates(event.getEntity(), victim)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player victim && isFriendlyDamage(victim, event.getSource())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof Player victim && isFriendlyDamage(victim, event.getSource())) {
            event.setCanceled(true);
        }
    }

    // Периодическая подсветка команд на всю карту на 5 секунд!
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || activeMatchLevel == null) return;
        if (!teamRevealEnabled) return;

        boolean shouldRun = matchActive || GasZoneManager.isActive();
        if (!shouldRun && teamRevealActiveTicks <= 0) return;

        if (teamRevealActiveTicks > 0) {
            teamRevealActiveTicks--;
            return;
        }

        if (shouldRun) {
            teamRevealCooldownTicks--;
            if (teamRevealCooldownTicks <= 0) {
                triggerTeamRevealNow(activeMatchLevel);
            }
        }
    }

    // При респавне выбывшего (0 жизней) — переводим в Наблюдателя и привязываем к виду от 1-го лица напарника!
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        syncScoreboardColor(sp.serverLevel(), sp, getTeam(sp.getUUID()));
        if (!isEliminatedSpectator(sp.getUUID())) return;

        ServerLevel level = sp.serverLevel();
        level.getServer().execute(() -> {
            if (!isEliminatedSpectator(sp.getUUID())) return;
            sp.setGameMode(GameType.SPECTATOR);
            ServerPlayer mate = findAliveTeammate(sp);
            if (mate != null) {
                sp.teleportTo(mate.serverLevel(), mate.getX(), mate.getY(), mate.getZ(), mate.getYRot(), mate.getXRot());
                sp.setCamera(mate); // Вид от 1-го лица за своим тиммейтом!
                sp.displayClientMessage(Component.literal(
                        "§c[ГУЛАГ] §fВы наблюдаете за §a" + mate.getGameProfile().getName()
                                + " §fот 1-го лица. Напарник может выкупить вас на Станции покупок!"), false);
            } else {
                sp.displayClientMessage(Component.literal("§c[ГУЛАГ] §7Ваши жизни закончились!"), false);
            }
        });
    }

    // Постоянно удерживаем выбывшего игрока в режиме наблюдения от 1-го лица за живым тиммейтом!
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer sp)) return;
        if (sp.tickCount % 5 != 0) return;

        if (matchActive && isEliminatedSpectator(sp.getUUID())) {
            if (!sp.isSpectator()) sp.setGameMode(GameType.SPECTATOR);
            Entity cam = sp.getCamera();
            boolean validMateCam = (cam instanceof ServerPlayer cp)
                    && !cp.getUUID().equals(sp.getUUID())
                    && cp.isAlive()
                    && !cp.isSpectator()
                    && areTeammates(sp, cp);

            if (!validMateCam) {
                ServerPlayer mate = findAliveTeammate(sp);
                if (mate != null) {
                    if (sp.level() != mate.level() || sp.distanceToSqr(mate) > 16.0 * 16.0) {
                        sp.teleportTo(mate.serverLevel(), mate.getX(), mate.getY(), mate.getZ(), mate.getYRot(), mate.getXRot());
                    }
                    sp.setCamera(mate);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            activeMatchLevel = sp.serverLevel();
            PLAYER_NAMES.put(sp.getUUID(), sp.getGameProfile().getName());
            if (!PLAYER_LIVES.containsKey(sp.getUUID())) {
                PLAYER_LIVES.put(sp.getUUID(), maxLivesPerPlayer);
            }
            syncScoreboardColor(sp.serverLevel(), sp, getTeam(sp.getUUID()));
            broadcastTeams(sp.serverLevel());
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && matchActive) {
            MATCH_PARTICIPANTS.remove(sp.getUUID());
            ELIMINATED_SPECTATORS.remove(sp.getUUID());
            checkVictoryCondition(sp.serverLevel());
            broadcastTeams(sp.serverLevel());
        }
    }
}
