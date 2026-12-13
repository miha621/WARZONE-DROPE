package com.warzone.drop.data;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.PlayCutsceneSoundS2CPacket;
import com.warzone.drop.network.SyncGulagStateS2CPacket;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import com.warzone.drop.entity.GulagBossEntity;
import com.warzone.drop.entity.ModEntities;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Полноценная система ГУЛАГа Warzone (v3.0.0):
 * - Автоматическая тюремная арена (душевые Верданска с балконом зрителей, камерами, железными воротами и флагом)
 *   + поддержка своей кастомной арены!
 * - Полный бэкап инвентаря/брони при входе -> чистый инвентарь внутри -> стоковое оружие TaCZ по рандомному
 *   классу без обвесов + 2–3 магазина -> полный возврат всего лута и высадка на парашюте при победе!
 * - Дуэль 1 на 1 против другого игрока ИЛИ против Босса-Охранника ГУЛАГа (не убил босса / погиб -> Наблюдатель!).
 * - Плавная 3.25-секундная кат-сцена попадания в ГУЛАГ, Овертайм с захватом флага в центре,
 *   снежки-камни на балконе зрителей и автоматическое закрытие ГУЛАГа в финальных фазах зоны!
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class GulagManager {
    // Состояния клиента ГУЛАГа (для кат-сцены и HUD)
    public static final int GSTATE_NONE = 0;
    public static final int GSTATE_INTRO = 1;
    public static final int GSTATE_BALCONY_WAIT = 2;
    public static final int GSTATE_COUNTDOWN = 3;
    public static final int GSTATE_FIGHT = 4;
    public static final int GSTATE_OVERTIME = 5;

    public static final int INTRO_TICKS = 110;         // 5.5с кат-сцена от 1-го лица: бойцы ведут вас по коридору в ГУЛАГ!
    public static final int COUNTDOWN_TICKS = 60;      // 3с отсчёт в стартовых клетках
    public static final int FIGHT_TICKS = 600;         // 30с основной дуэли
    public static final int OVERTIME_TICKS = 300;      // 15с овертайм с флагом в центре
    public static final int SOLO_BOSS_WAIT_TICKS = 300;// 15с ожидания второго игрока до выхода Босса-Охранника
    public static final int FLAG_CAPTURE_NEEDED = 60;  // 3с удержания флага в овертайме

    private static class SavedLoot {
        final ListTag inventoryTag;
        final int armorPoints;
        final double returnX, returnY, returnZ;
        final boolean isTestMatch;
        SavedLoot(ListTag inv, int armorPts, double rx, double ry, double rz, boolean isTest) {
            this.inventoryTag = inv; this.armorPoints = armorPts;
            this.returnX = rx; this.returnY = ry; this.returnZ = rz;
            this.isTestMatch = isTest;
        }
    }

    private static class ActiveDuel {
        UUID fighterA;
        UUID fighterB; // null если бой против Босса-Охранника!
        UUID jailerBossUuid;
        GulagBossEntity jailerBossRef;
        boolean bossFight;
        boolean bossConfirmedAlive;
        int bossRetryTicks;
        ServerBossEvent bossBar;
        GulagWeaponProvider.RolledLoadout loadout;
        boolean testDuel;
        int phase; // GSTATE_INTRO -> GSTATE_COUNTDOWN -> GSTATE_FIGHT -> GSTATE_OVERTIME
        int timerTicks;
        int flagTicksA = 0;
        int flagTicksB = 0;
    }

    public static boolean gulagEnabled = true;
    private static boolean gulagClosedForMatch = false;
    private static boolean hasCustomArena = false;       // Заданы ли свои координаты (X/Y/Z) с компьютера ГУЛАГа
    private static boolean useCustomBuilding = false;    // true = игрок сам построил арену (не перезаписывать блоками!)
    private static boolean autoSurfaceY = true;          // true = автоматически ставить на поверхность земли по X/Z
    public static double bossMaxHealth = 120.0D;         // Настраиваемое ХП Босса ГУЛАГа (от 0 до бесконечности)
    public static boolean bossInfiniteHealth = false;    // true = бесконечное ХП босса (∞)
    private static BlockPos arenaCenter = new BlockPos(850, 225, 850);
    private static boolean autoArenaBuilt = false;
    private static ServerLevel activeLevel = null;

    // Участники, уже использовавшие свой шанс ГУЛАГа в текущем матче
    private static final Set<UUID> USED_GULAG_THIS_MATCH = new HashSet<>();
    // Все игроки, находящиеся сейчас в ГУЛАГе (очередь на балконе или активная дуэль)
    private static final Map<UUID, SavedLoot> SAVED_LOOT = new HashMap<>();
    // Очередь ожидающих на балконе зрителей
    private static final Deque<UUID> WAIT_QUEUE = new ArrayDeque<>();
    private static int soloWaitTicks = 0;
    private static ActiveDuel currentDuel = null;

    public static boolean isInGulag(UUID uuid) {
        return SAVED_LOOT.containsKey(uuid);
    }

    public static boolean isGulagClosed() { return gulagClosedForMatch; }
    public static boolean isArenaBuiltOnMap() { return autoArenaBuilt; }
    public static boolean isUsingCustomCoords() { return hasCustomArena; }
    public static boolean isUsingCustomBuilding() { return useCustomBuilding; }
    public static boolean isAutoSurfaceY() { return autoSurfaceY; }
    public static double getBossMaxHealth() { return bossMaxHealth; }
    public static boolean isBossInfiniteHealth() { return bossInfiniteHealth; }
    public static int getArenaMapX() { return arenaCenter.getX(); }
    public static int getArenaMapY() { return arenaCenter.getY(); }
    public static int getArenaMapZ() { return arenaCenter.getZ(); }

    /**
     * Проверяет, находится ли точка (x, y, z) внутри герметичной локации ГУЛАГ
     * (основная арена + оба коридора конвоя + вышки) — внутри НЕ бывает газа и урона от него!
     */
    public static boolean isInsideGulagLocation(double x, double y, double z) {
        if (!autoArenaBuilt && !hasCustomArena) return false;
        double dx = Math.abs(x - (arenaCenter.getX() + 0.5));
        double dz = Math.abs(z - (arenaCenter.getZ() + 0.5));
        double dy = y - arenaCenter.getY();
        return dx <= 16.0 && dz <= 32.0 && dy >= -3.0 && dy <= 20.0;
    }

    public static boolean canEnterGulag(ServerPlayer player) {
        if (!gulagEnabled || gulagClosedForMatch) return false;
        if (isInGulag(player.getUUID())) return false;
        return !USED_GULAG_THIS_MATCH.contains(player.getUUID());
    }

    public static void resetForNewMatch() {
        USED_GULAG_THIS_MATCH.clear();
        gulagClosedForMatch = false;
        soloWaitTicks = 0;
    }

    /**
     * Сразу при запуске игры строит настоящую локацию-крепость ГУЛАГ прямо на карте (с коридорами конвоя,
     * башнями охраны и тюремной ареной внутри) и сообщает координаты всем игрокам!
     */
    public static void spawnArenaForMatch(ServerLevel sl, double mapCenterX, double mapCenterZ, float zoneRadius) {
        activeLevel = sl;
        resetForNewMatch();
        if (!gulagEnabled) return;

        // Если первая арена ГУЛАГа уже стоит на карте — НЕ строим новую (экономим FPS и память)!
        if (!autoArenaBuilt) {
            if (hasCustomArena) {
                int gx = arenaCenter.getX();
                int gz = arenaCenter.getZ();
                int gy = arenaCenter.getY();
                if (autoSurfaceY && !useCustomBuilding) {
                    sl.getChunk(gx >> 4, gz >> 4);
                    int surfY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
                    gy = Mth.clamp(surfY, sl.getMinBuildHeight() + 8, sl.getMaxBuildHeight() - 24);
                    arenaCenter = new BlockPos(gx, gy, gz);
                }
                if (!useCustomBuilding) {
                    buildVerdanskGulagArena(sl, arenaCenter);
                }
                autoArenaBuilt = true;
            } else {
                int offset = Mth.clamp((int) (zoneRadius * 0.72F), 75, 220);
                int gx = Mth.floor(mapCenterX) + offset;
                int gz = Mth.floor(mapCenterZ) + offset;
                sl.getChunk(gx >> 4, gz >> 4);
                int surfY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
                int gy = Mth.clamp(surfY, sl.getMinBuildHeight() + 8, sl.getMaxBuildHeight() - 24);
                arenaCenter = new BlockPos(gx, gy, gz);
                buildVerdanskGulagArena(sl, arenaCenter);
                autoArenaBuilt = true;
            }
        }
        for (ServerPlayer sp : sl.players()) {
            sp.displayClientMessage(Component.literal(
                    String.format("§7[ГУЛАГ] §fЛокация ГУЛАГ готова на карте (X: %d, Y: %d, Z: %d) — внутри полная защита от газа!",
                            arenaCenter.getX(), arenaCenter.getY(), arenaCenter.getZ())), false);
        }
    }

    private static void applyBossHpSetting(ServerLevel sl, double hp, boolean infinite) {
        if (infinite || Double.isInfinite(hp)) {
            bossInfiniteHealth = true;
        } else {
            bossInfiniteHealth = false;
            bossMaxHealth = (Double.isNaN(hp) || hp < 0.0D) ? 0.0D : hp;
        }
        // Если прямо сейчас идёт дуэль с Боссом — сразу обновляем его ХП!
        if (sl != null && currentDuel != null && currentDuel.jailerBossUuid != null) {
            Entity be = sl.getEntity(currentDuel.jailerBossUuid);
            if (be instanceof GulagBossEntity boss && boss.isAlive()) {
                boss.configureBossHealth(bossMaxHealth, bossInfiniteHealth);
                if (currentDuel.bossBar != null) {
                    currentDuel.bossBar.setProgress(boss.getBossBarProgress());
                    currentDuel.bossBar.setName(buildBossBarTitle(boss));
                }
            }
        }
    }

    private static String getBossHpDisplayLabel() {
        return bossInfiniteHealth ? "∞ HP" : (GulagBossEntity.formatHp(bossMaxHealth) + " HP");
    }

    private static Component buildBossBarTitle(GulagBossEntity boss) {
        if (boss.isInfiniteHp()) {
            return Component.literal("§c§l☠ ОХРАННИК ГУЛАГА §d[∞ HP]");
        }
        return Component.literal("§c§l☠ ОХРАННИК ГУЛАГА §7["
                + GulagBossEntity.formatHp(boss.getEffectiveHp()) + " / "
                + GulagBossEntity.formatHp(boss.getEffectiveMaxHp()) + " HP]");
    }

    public static void configureFromComputer(ServerPlayer sp, int x, int y, int z, boolean enabled,
                                             boolean customCoords, boolean customBuilding, boolean autoY,
                                             double bossHp, boolean bossInf) {
        ServerLevel sl = sp.serverLevel();
        activeLevel = sl;
        gulagEnabled = enabled;
        hasCustomArena = customCoords;
        useCustomBuilding = customBuilding;
        autoSurfaceY = autoY;
        applyBossHpSetting(sl, bossHp, bossInf);

        int finalY = y;
        if (customCoords && autoY && !customBuilding) {
            sl.getChunk(x >> 4, z >> 4);
            finalY = Mth.clamp(sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z),
                    sl.getMinBuildHeight() + 8, sl.getMaxBuildHeight() - 24);
        }
        if (customCoords) {
            arenaCenter = new BlockPos(x, finalY, z);
            if (customBuilding) autoArenaBuilt = true;
        }
        TeamManager.broadcastTeams(sl);
        sp.displayClientMessage(Component.literal(
                customCoords
                        ? String.format("§a[ПУЛЬТ ГУЛАГа] §fСохранено (X:%d Y:%d Z:%d | %s | Босс: %s).",
                                x, finalY, z, customBuilding ? "Своя постройка" : "Авто-крепость", getBossHpDisplayLabel())
                        : String.format("§a[ПУЛЬТ ГУЛАГа] §fНастройки сохранены (Авто-позиция | Босс: %s).", getBossHpDisplayLabel())), true);
    }

    public static void configureAndBuildNow(ServerPlayer sp, int x, int y, int z, boolean enabled,
                                            boolean customBuilding, boolean autoY,
                                            double bossHp, boolean bossInf) {
        ServerLevel sl = sp.serverLevel();
        activeLevel = sl;
        gulagEnabled = enabled;
        hasCustomArena = true;
        useCustomBuilding = customBuilding;
        autoSurfaceY = autoY;
        applyBossHpSetting(sl, bossHp, bossInf);

        int finalY = y;
        if (autoY && !customBuilding) {
            sl.getChunk(x >> 4, z >> 4);
            finalY = Mth.clamp(sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z),
                    sl.getMinBuildHeight() + 8, sl.getMaxBuildHeight() - 24);
        }
        if (autoArenaBuilt && !useCustomBuilding) {
            clearArenaBlocks(sl, arenaCenter);
        }
        arenaCenter = new BlockPos(x, finalY, z);
        if (!customBuilding) {
            buildVerdanskGulagArena(sl, arenaCenter);
        }
        autoArenaBuilt = true;
        TeamManager.broadcastTeams(sl);
        sp.displayClientMessage(Component.literal(
                customBuilding
                        ? String.format("§a[ПУЛЬТ ГУЛАГа] §fСвоя арена привязана (%d, %d, %d) | Босс: %s!", x, finalY, z, getBossHpDisplayLabel())
                        : String.format("§a[ПУЛЬТ ГУЛАГа] §fКрепость ГУЛАГ построена (%d, %d, %d) | Босс: %s!", x, finalY, z, getBossHpDisplayLabel())), false);
    }

    public static void buildGulagLocationNearPlayer(ServerPlayer sp) {
        ServerLevel sl = sp.serverLevel();
        activeLevel = sl;
        hasCustomArena = false;
        useCustomBuilding = false;
        int gx = sp.blockPosition().getX() + 54;
        int gz = sp.blockPosition().getZ() + 24;
        sl.getChunk(gx >> 4, gz >> 4);
        int surfY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
        int gy = Mth.clamp(surfY, sl.getMinBuildHeight() + 8, sl.getMaxBuildHeight() - 24);
        if (autoArenaBuilt && !useCustomBuilding) {
            clearArenaBlocks(sl, arenaCenter);
        }
        arenaCenter = new BlockPos(gx, gy, gz);
        buildVerdanskGulagArena(sl, arenaCenter);
        autoArenaBuilt = true;
        TeamManager.broadcastTeams(sl);
        sp.displayClientMessage(Component.literal(
                String.format("§a[ТЕСТ] §fКрепость ГУЛАГ построена на карте рядом с вами (X: %d, Y: %d, Z: %d)! Отмечена на спутниковой карте.",
                        gx, gy, gz)), false);
    }

    public static void setCustomArenaAtPlayer(ServerPlayer sp) {
        hasCustomArena = true;
        useCustomBuilding = true;
        autoSurfaceY = false;
        arenaCenter = sp.blockPosition();
        autoArenaBuilt = true;
        TeamManager.broadcastTeams(sp.serverLevel());
        sp.displayClientMessage(Component.literal(
                String.format("§a[ГУЛАГ] §fКастомная арена установлена в точке (%d, %d, %d)!",
                        arenaCenter.getX(), arenaCenter.getY(), arenaCenter.getZ())), false);
    }

    public static void resetToAutoArena(ServerPlayer sp) {
        hasCustomArena = false;
        useCustomBuilding = false;
        autoSurfaceY = true;
        TeamManager.broadcastTeams(sp.serverLevel());
        sp.displayClientMessage(Component.literal("§e[ГУЛАГ] §fВключена автоматическая тюремная арена Верданска!"), false);
    }

    /**
     * Полностью удаляет построенную арену ГУЛАГа с карты (крепость, вышки и оба коридора),
     * разгружая мир и ПК, и убирает маркер ГУЛАГа со спутниковой карты!
     */
    public static void deleteGulagArena(ServerPlayer sp) {
        ServerLevel sl = sp.serverLevel();
        activeLevel = sl;
        forceStopAll(sl);

        if (autoArenaBuilt && !useCustomBuilding) {
            clearArenaBlocks(sl, arenaCenter);
        }
        autoArenaBuilt = false;
        hasCustomArena = false;
        useCustomBuilding = false;
        TeamManager.broadcastTeams(sl);
        sp.displayClientMessage(Component.literal("§c[ПУЛЬТ ГУЛАГа] §fАрена ГУЛАГа полностью удалена с карты!"), false);
    }

    private static void clearArenaBlocks(ServerLevel sl, BlockPos c) {
        BlockState air = Blocks.AIR.defaultBlockState();
        // 1. Очищаем основную крепость и 4 угловые вышки (-10..+10, -14..+14, y=0..16)
        for (int dx = -10; dx <= 10; dx += 10) {
            for (int dz = -28; dz <= 28; dz += 14) {
                sl.getChunk((c.getX() + dx) >> 4, (c.getZ() + dz) >> 4);
            }
        }
        for (int x = -10; x <= 10; x++) {
            for (int z = -14; z <= 14; z++) {
                for (int y = 0; y <= 16; y++) {
                    sl.setBlock(c.offset(x, y, z), air, 2);
                }
            }
        }
        // 2. Очищаем северный и южный коридоры конвоя (x=-5..+5, dist=15..27, y=0..5)
        for (int sign : new int[]{-1, 1}) {
            for (int dist = 15; dist <= 27; dist++) {
                int z = sign * dist;
                for (int x = -5; x <= 5; x++) {
                    for (int y = 0; y <= 5; y++) {
                        sl.setBlock(c.offset(x, y, z), air, 2);
                    }
                }
            }
        }
    }

    /**
     * Закрытие ГУЛАГа на последних фазах газовой зоны: все ожидающие на балконе выходят на парашюте!
     */
    public static void closeGulagForLateZone(ServerLevel level) {
        if (gulagClosedForMatch) return;
        gulagClosedForMatch = true;
        for (ServerPlayer sp : level.players()) {
            sp.displayClientMessage(Component.literal("§c[ГУЛАГ ЗАКРЫТ] §fНа финальных фазах ГУЛАГ больше не работает!"), false);
        }
        // Всех ожидающих на балконе выпускаем в бой с возвратом лута
        while (!WAIT_QUEUE.isEmpty()) {
            UUID uid = WAIT_QUEUE.poll();
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(uid);
            if (sp != null) {
                releaseWinnerToSky(level, sp, "§a[ГУЛАГ ЗАКРЫТ] §fВы автоматически возвращены в бой с вашим лутом!");
            }
        }
    }

    /**
     * Отправляет игрока в ГУЛАГ (из реального матча при 0 жизней).
     */
    public static boolean sendPlayerToGulag(ServerPlayer player) {
        if (!canEnterGulag(player)) return false;
        ServerLevel sl = player.serverLevel();
        activeLevel = sl;
        USED_GULAG_THIS_MATCH.add(player.getUUID());

        ensureArenaReady(sl, player);
        backupAndClearInventory(player, false);

        for (ServerPlayer sp : sl.players()) {
            sp.displayClientMessage(Component.literal(
                    "§c[ГУЛАГ] §fИгрок §e" + player.getGameProfile().getName() + " §fпопал в ГУЛАГ!"), false);
        }

        enqueueAndTryStart(sl, player, false);
        return true;
    }

    /**
     * Тест ГУЛАГа vs Босс-Охранник (с Тестового планшета!) — работает даже без активного матча!
     */
    public static void startTestGulagBoss(ServerPlayer player) {
        ServerLevel sl = player.serverLevel();
        activeLevel = sl;
        if (isInGulag(player.getUUID())) {
            player.displayClientMessage(Component.literal("§e[ТЕСТ ГУЛАГА] §fВы уже находитесь в ГУЛАГе!"), true);
            return;
        }
        if (currentDuel != null) {
            forceStopAll(sl);
        }
        ensureArenaReady(sl, player);
        backupAndClearInventory(player, true);
        startDuelInternal(sl, player, null, true);
    }

    /**
     * Тест ГУЛАГа 1 на 1 против ближайшего игрока (если никого нет — запускает против Босса-Охранника!).
     */
    public static void startTestGulagPvp(ServerPlayer player) {
        ServerLevel sl = player.serverLevel();
        activeLevel = sl;
        if (currentDuel != null) forceStopAll(sl);

        ServerPlayer opponent = null;
        double bestDist = Double.MAX_VALUE;
        for (ServerPlayer other : sl.players()) {
            if (other.getUUID().equals(player.getUUID()) || !other.isAlive()) continue;
            double d = other.distanceToSqr(player);
            if (d < bestDist) {
                bestDist = d;
                opponent = other;
            }
        }

        if (opponent == null) {
            player.displayClientMessage(Component.literal("§e[ТЕСТ ГУЛАГА] §fДругих игроков нет — запускаем дуэль против Босса-Охранника!"), false);
            startTestGulagBoss(player);
            return;
        }

        ensureArenaReady(sl, player);
        backupAndClearInventory(player, true);
        backupAndClearInventory(opponent, true);
        startDuelInternal(sl, player, opponent, true);
    }

    private static boolean canPairAsEnemies(UUID a, UUID b) {
        if (a == null || b == null || a.equals(b)) return false;
        int teamA = TeamManager.getTeam(a);
        int teamB = TeamManager.getTeam(b);
        // Одиночки (команда 0) или игроки из ПРОТИВОПОЛОЖНЫХ команд могут драться 1 на 1!
        return teamA == 0 || teamB == 0 || teamA != teamB;
    }

    private static ServerPlayer pollOpposingEnemy(ServerLevel sl, UUID requesterId) {
        for (UUID candId : new ArrayList<>(WAIT_QUEUE)) {
            if (!canPairAsEnemies(requesterId, candId)) continue;
            ServerPlayer cand = sl.getServer().getPlayerList().getPlayer(candId);
            if (cand != null && cand.isAlive() && isInGulag(candId)) {
                WAIT_QUEUE.remove(candId);
                return cand;
            } else {
                WAIT_QUEUE.remove(candId);
            }
        }
        return null;
    }

    private static void enqueueAndTryStart(ServerLevel sl, ServerPlayer player, boolean isTest) {
        if (currentDuel == null) {
            ServerPlayer enemy = pollOpposingEnemy(sl, player.getUUID());
            if (enemy != null) {
                startDuelInternal(sl, enemy, player, isTest);
                return;
            }
            WAIT_QUEUE.add(player.getUUID());
            soloWaitTicks = SOLO_BOSS_WAIT_TICKS;
            placeOnBalcony(sl, player);
            player.displayClientMessage(Component.literal(
                    "§e[ГУЛАГ] §fВы на балконе ожидания. Ждём врага из другой команды (15с), иначе выйдет §cБосс ГУЛАГа§f!"), false);
        } else {
            WAIT_QUEUE.add(player.getUUID());
            placeOnBalcony(sl, player);
            player.displayClientMessage(Component.literal(
                    "§e[ГУЛАГ] §fСейчас идёт чужая дуэль! Наблюдайте с балкона и кидайте камни [ПКМ]!"), false);
        }
    }

    private static void backupAndClearInventory(ServerPlayer player, boolean isTest) {
        GasZoneManager.tryAutoUnequipGasMask(player, true);
        WarzonePlayerData.clearDowned(player);

        ListTag invCopy = new ListTag();
        player.getInventory().save(invCopy);
        int savedArmor = WarzonePlayerData.getArmorPoints(player);
        SAVED_LOOT.put(player.getUUID(), new SavedLoot(invCopy, savedArmor, player.getX(), player.getY(), player.getZ(), isTest));

        // Полностью очищаем инвентарь в ГУЛАГе (и убираем бронепластины на время дуэли)
        player.getInventory().clearContent();
        WarzonePlayerData.setArmorPoints(player, 0);
        player.setGameMode(GameType.SURVIVAL);
        player.setCamera(player);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.removeAllEffects();
        player.inventoryMenu.broadcastChanges();
    }

    private static void restoreSavedInventory(ServerPlayer player) {
        SavedLoot saved = SAVED_LOOT.remove(player.getUUID());
        if (saved == null) return;
        player.getInventory().clearContent();
        player.getInventory().load(saved.inventoryTag);
        WarzonePlayerData.setArmorPoints(player, saved.armorPoints);
        player.inventoryMenu.broadcastChanges();
    }

    private static void placeOnBalcony(ServerLevel sl, ServerPlayer player) {
        // Ставим зрителя ровно на боковой балкон (x = +9, y = +6.1) лицом в центр арены!
        double bx = arenaCenter.getX() + 9.0;
        double by = arenaCenter.getY() + 6.1;
        double bz = arenaCenter.getZ() + 0.5 + (sl.random.nextDouble() - 0.5) * 8.0;
        player.teleportTo(sl, bx, by, bz, 90.0F, 28.0F);
        player.getInventory().clearContent();
        player.getInventory().setItem(0, new ItemStack(Items.SNOWBALL, 16));
        player.getInventory().selected = 0;
        player.inventoryMenu.broadcastChanges();
        sendGulagSync(player, GSTATE_BALCONY_WAIT, soloWaitTicks, SOLO_BOSS_WAIT_TICKS, true, false, 0.0F, "Ожидание соперника", "");
    }

    private static void startDuelInternal(ServerLevel sl, ServerPlayer pA, ServerPlayer pB, boolean isTest) {
        GulagWeaponProvider.RolledLoadout loadout = GulagWeaponProvider.rollRandomClassLoadout();

        ActiveDuel duel = new ActiveDuel();
        duel.fighterA = pA.getUUID();
        duel.fighterB = (pB != null) ? pB.getUUID() : null;
        duel.bossFight = (pB == null);
        duel.loadout = loadout;
        duel.testDuel = isTest;
        duel.phase = GSTATE_INTRO;
        duel.timerTicks = INTRO_TICKS;
        currentDuel = duel;

        // Закрываем железные ворота стартовых камер на время интро и отсчёта!
        setCellGates(sl, true);
        setCorridorDoors(sl, true);
        setOvertimeFlagVisual(sl, false);

        // Выдаём обоим бойцам одинаковое случайное стоковое оружие TaCZ + 2-3 магазина
        GulagWeaponProvider.equipDuelLoadout(pA, loadout);
        teleportToCell(sl, pA, true);
        pA.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, INTRO_TICKS + COUNTDOWN_TICKS, 4, false, false, false));

        if (pB != null) {
            GulagWeaponProvider.equipDuelLoadout(pB, loadout);
            teleportToCell(sl, pB, false);
            pB.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, INTRO_TICKS + COUNTDOWN_TICKS, 4, false, false, false));
        } else {
            // Спавним Босса-Охранника ГУЛАГа в противоположной камере!
            spawnJailerBoss(sl, duel, pA);
        }

        String oppA = (pB != null) ? pB.getGameProfile().getName() : "БОСС-ОХРАННИК ГУЛАГА";
        sendGulagSync(pA, GSTATE_INTRO, INTRO_TICKS, INTRO_TICKS, true, pB == null, 0.0F, oppA, loadout.getHudLabel());
        pA.playNotifySound(ModSounds.RAMP_OPEN.get(), SoundSource.AMBIENT, 1.0F, 0.55F);

        if (pB != null) {
            sendGulagSync(pB, GSTATE_INTRO, INTRO_TICKS, INTRO_TICKS, false, false, 0.0F, pA.getGameProfile().getName(), loadout.getHudLabel());
            pB.playNotifySound(ModSounds.RAMP_OPEN.get(), SoundSource.AMBIENT, 1.0F, 0.55F);
        }
    }

    private static void teleportToCell(ServerLevel sl, ServerPlayer p, boolean sideA) {
        double cx = arenaCenter.getX() + 0.5;
        double cy = arenaCenter.getY() + 1.05;
        double cz = arenaCenter.getZ() + (sideA ? -11.0 : 11.0) + 0.5;
        float yaw = sideA ? 0.0F : 180.0F;
        p.teleportTo(sl, cx, cy, cz, yaw, 0.0F);
        p.setDeltaMovement(0, 0, 0);
        p.hurtMarked = true;
    }

    private static void spawnJailerBoss(ServerLevel sl, ActiveDuel duel, ServerPlayer target) {
        double bx = arenaCenter.getX() + 0.5;
        double by = arenaCenter.getY() + 1.05;
        double bz = arenaCenter.getZ() + 11.5;

        // Гарантированно прогружаем чанк камеры босса и очищаем 2 блока от случайных препятствий!
        sl.getChunk(Mth.floor(bx) >> 4, Mth.floor(bz) >> 4);
        BlockPos bossCell = new BlockPos(Mth.floor(bx), Mth.floor(by), Mth.floor(bz));
        if (!sl.getBlockState(bossCell).isAir()) sl.setBlock(bossCell, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (!sl.getBlockState(bossCell.above()).isAir()) sl.setBlock(bossCell.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);

        GulagBossEntity boss = ModEntities.GULAG_BOSS.get().create(sl);
        if (boss == null) return;

        boss.moveTo(bx, by, bz, 180.0F, 0.0F);
        boss.setCustomName(Component.literal("§c§l☠ ОХРАННИК ГУЛАГА"));
        boss.setCustomNameVisible(true);
        boss.setPersistenceRequired();
        boss.configureBossHealth(bossMaxHealth, bossInfiniteHealth);

        boss.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, INTRO_TICKS + COUNTDOWN_TICKS, 6, false, false, false));
        boss.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, INTRO_TICKS + COUNTDOWN_TICKS, 4, false, false, false));
        boss.setTarget(target);
        boolean added = sl.addFreshEntity(boss);

        duel.jailerBossUuid = boss.getUUID();
        duel.jailerBossRef = added ? boss : null;
        duel.bossConfirmedAlive = added && boss.isAlive();
        duel.bossRetryTicks = 0;

        if (duel.bossBar == null) {
            duel.bossBar = new ServerBossEvent(buildBossBarTitle(boss),
                    BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
            duel.bossBar.addPlayer(target);
        } else {
            duel.bossBar.setName(buildBossBarTitle(boss));
        }
        duel.bossBar.setProgress(boss.getBossBarProgress());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || activeLevel == null) return;
        ServerLevel sl = activeLevel;

        // Автоматическое закрытие ГУЛАГа в последней фазе зоны (если не тестовый режим)
        if (TeamManager.isMatchActive() && GasZoneManager.isActive() && !gulagClosedForMatch) {
            if (GasZoneManager.isLastStageForGulagClose()) {
                closeGulagForLateZone(sl);
            }
        }

        // Очередь ожидания: сводим ТОЛЬКО врагов из разных команд; если врагов нет -> бой с Боссом ГУЛАГа!
        if (currentDuel == null) {
            if (!WAIT_QUEUE.isEmpty()) {
                ServerPlayer first = pollValidPlayer(sl);
                if (first == null) return;
                ServerPlayer enemy = pollOpposingEnemy(sl, first.getUUID());
                if (enemy != null) {
                    startDuelInternal(sl, first, enemy, false);
                    return;
                }
                // Противника из другой команды нет — возвращаем в начало очереди и тикаем таймер до Босса!
                WAIT_QUEUE.addFirst(first.getUUID());
                soloWaitTicks--;
                if (soloWaitTicks % 20 == 0) {
                    sendGulagSync(first, GSTATE_BALCONY_WAIT, Math.max(0, soloWaitTicks), SOLO_BOSS_WAIT_TICKS,
                            true, false, 0.0F, "Ждём врага (Босс через " + Math.max(0, (soloWaitTicks + 19) / 20) + "с)", "");
                }
                if (soloWaitTicks <= 0) {
                    WAIT_QUEUE.poll();
                    startDuelInternal(sl, first, null, false);
                }
            }
            return;
        }

        tickActiveDuel(sl, currentDuel);
    }

    private static ServerPlayer pollValidPlayer(ServerLevel sl) {
        while (!WAIT_QUEUE.isEmpty()) {
            UUID uid = WAIT_QUEUE.poll();
            ServerPlayer sp = sl.getServer().getPlayerList().getPlayer(uid);
            if (sp != null && sp.isAlive() && isInGulag(uid)) return sp;
        }
        return null;
    }

    private static void tickActiveDuel(ServerLevel sl, ActiveDuel duel) {
        ServerPlayer pA = sl.getServer().getPlayerList().getPlayer(duel.fighterA);
        ServerPlayer pB = (duel.fighterB != null) ? sl.getServer().getPlayerList().getPlayer(duel.fighterB) : null;

        if (pA == null) {
            if (pB != null) finishDuel(sl, duel, pB, null);
            else cleanupDuel(sl, duel);
            return;
        }
        if (duel.fighterB != null && pB == null) {
            finishDuel(sl, duel, pA, null);
            return;
        }

        // Надёжная проверка Босса-Охранника (исправляет баг преждевременного выхода без спавна босса!)
        GulagBossEntity boss = null;
        if (duel.bossFight) {
            GulagBossEntity v = duel.jailerBossRef;
            if ((v == null || v.isRemoved()) && duel.jailerBossUuid != null) {
                Entity be = sl.getEntity(duel.jailerBossUuid);
                if (be instanceof GulagBossEntity gb) v = gb;
            }

            if (v != null && v.isAlive() && !v.isRemoved()) {
                boss = v;
                duel.jailerBossRef = v;
                duel.bossConfirmedAlive = true;
                duel.bossRetryTicks = 0;
                if (duel.bossBar != null) {
                    duel.bossBar.setProgress(v.getBossBarProgress());
                    duel.bossBar.setName(buildBossBarTitle(v));
                }
                if (duel.phase >= GSTATE_FIGHT && v.getTarget() == null) v.setTarget(pA);
            } else if (v != null && v.isDeadOrDying() && duel.phase >= GSTATE_FIGHT) {
                // Босс-Охранник реально убит в бою -> ПОБЕДА игрока!
                finishDuel(sl, duel, pA, null);
                return;
            } else {
                // Босс не успел заспавниться / чанк не прогрузился / исчез до боя -> ПЕРЕСПАВНИВАЕМ босса!
                duel.bossRetryTicks++;
                if (duel.phase < GSTATE_FIGHT || !duel.bossConfirmedAlive || duel.bossRetryTicks <= 10) {
                    if (duel.bossRetryTicks == 1 || duel.bossRetryTicks % 5 == 0) {
                        spawnJailerBoss(sl, duel, pA);
                    }
                } else {
                    // Если босс уже был в бою и исчез окончательно — засчитываем победу
                    finishDuel(sl, duel, pA, null);
                    return;
                }
            }
        }

        // Удерживаем игроков в стартовых клетках во время Интро и Отсчёта
        if (duel.phase == GSTATE_INTRO || duel.phase == GSTATE_COUNTDOWN) {
            keepInsideCell(pA, true);
            if (pB != null) keepInsideCell(pB, false);
        }

        duel.timerTicks--;

        // Переходы фаз дуэли + реалистичные звуки конвоя (шаги по бетону, открытие и захлопывание железной двери!)
        if (duel.phase == GSTATE_INTRO) {
            int introAge = INTRO_TICKS - duel.timerTicks;
            if (introAge >= 10 && introAge <= 76 && introAge % 11 == 0) {
                playDuelSound(pA, pB, SoundEvents.NETHERITE_BLOCK_STEP, 0.72F, 0.78F + (introAge % 22 == 0 ? 0.12F : 0.0F));
            }
            if (introAge == 74) {
                setCorridorDoors(sl, false); // Открываем железные ворота коридора в камеру!
                playDuelSound(pA, pB, SoundEvents.IRON_DOOR_OPEN, 1.0F, 0.65F);
                playDuelSound(pA, pB, ModSounds.RAMP_OPEN.get(), 0.75F, 0.55F);
            }
            if (introAge == 94) {
                setCorridorDoors(sl, true); // Захлопываем железные ворота за спиной пленника!
                playDuelSound(pA, pB, SoundEvents.IRON_DOOR_CLOSE, 1.15F, 0.60F);
                playDuelSound(pA, pB, SoundEvents.ANVIL_LAND, 0.45F, 0.55F);
            }
            if (duel.timerTicks <= 0) {
                setCorridorDoors(sl, true);
                duel.phase = GSTATE_COUNTDOWN;
                duel.timerTicks = COUNTDOWN_TICKS;
                playDuelSound(pA, pB, ModSounds.RED_BEEP.get(), 0.9F, 0.9F);
                syncDuelPlayers(duel, pA, pB, COUNTDOWN_TICKS);
            }
            return;
        }

        if (duel.phase == GSTATE_COUNTDOWN) {
            if (duel.timerTicks == 40 || duel.timerTicks == 20) {
                playDuelSound(pA, pB, ModSounds.RED_BEEP.get(), 0.9F, 1.1F);
            }
            if (duel.timerTicks <= 0) {
                duel.phase = GSTATE_FIGHT;
                duel.timerTicks = FIGHT_TICKS;
                setCellGates(sl, false); // Открываем железные решётки!
                if (boss != null && boss.isZeroHpBoss()) {
                    boss.kill(); // Если ХП босса выставлено на 0 — он мгновенно падает при открытии ворот!
                }
                playDuelSound(pA, pB, ModSounds.GREEN_HORN.get(), 1.15F, 1.05F);
                pA.displayClientMessage(Component.literal("§a§l[БОЙ!] §fУбей врага, чтобы вернуть свой лут и выйти из ГУЛАГа!"), true);
                if (pB != null) pB.displayClientMessage(Component.literal("§a§l[БОЙ!] §fУбей врага, чтобы вернуть свой лут и выйти из ГУЛАГа!"), true);
                syncDuelPlayers(duel, pA, pB, FIGHT_TICKS);
            }
            return;
        }

        if (duel.phase == GSTATE_FIGHT) {
            if (duel.timerTicks % 10 == 0) syncDuelPlayers(duel, pA, pB, FIGHT_TICKS);
            if (duel.timerTicks <= 0) {
                duel.phase = GSTATE_OVERTIME;
                duel.timerTicks = OVERTIME_TICKS;
                setOvertimeFlagVisual(sl, true);
                playDuelSound(pA, pB, ModSounds.RED_BEEP.get(), 0.95F, 0.85F);
                pA.displayClientMessage(Component.literal("§e§l[ОВЕРТАЙМ!] §fЗахвати флаг в центре арены (3с) или добей врага!"), true);
                if (pB != null) pB.displayClientMessage(Component.literal("§e§l[ОВЕРТАЙМ!] §fЗахвати флаг в центре арены (3с) или добей врага!"), true);
                syncDuelPlayers(duel, pA, pB, OVERTIME_TICKS);
            }
            return;
        }

        // GSTATE_OVERTIME: захват флага в центре арены!
        if (duel.phase == GSTATE_OVERTIME) {
            double cx = arenaCenter.getX() + 0.5;
            double cz = arenaCenter.getZ() + 0.5;
            boolean aOnFlag = Math.hypot(pA.getX() - cx, pA.getZ() - cz) <= 2.6 && Math.abs(pA.getY() - (arenaCenter.getY() + 1.0)) < 2.2;
            boolean bOnFlag = pB != null && Math.hypot(pB.getX() - cx, pB.getZ() - cz) <= 2.6 && Math.abs(pB.getY() - (arenaCenter.getY() + 1.0)) < 2.2;

            if (aOnFlag && !bOnFlag) duel.flagTicksA++;
            else if (duel.flagTicksA > 0) duel.flagTicksA = Math.max(0, duel.flagTicksA - 2);

            if (bOnFlag && !aOnFlag) duel.flagTicksB++;
            else if (duel.flagTicksB > 0) duel.flagTicksB = Math.max(0, duel.flagTicksB - 2);

            if (duel.flagTicksA >= FLAG_CAPTURE_NEEDED) {
                finishDuel(sl, duel, pA, pB);
                return;
            }
            if (duel.flagTicksB >= FLAG_CAPTURE_NEEDED && pB != null) {
                finishDuel(sl, duel, pB, pA);
                return;
            }

            if (duel.timerTicks % 5 == 0) syncDuelPlayers(duel, pA, pB, OVERTIME_TICKS);

            // Время овертайма вышло! Если это бой против Босса-Охранника — игрок НЕ убил босса -> проигрыш -> НАБЛЮДАТЕЛЬ!
            if (duel.timerTicks <= 0) {
                if (duel.jailerBossUuid != null) {
                    pA.displayClientMessage(Component.literal("§c[ГУЛАГ ПРОИГРАН] §fВы не успели убить Охранника ГУЛАГа!"), false);
                    finishDuel(sl, duel, null, pA);
                } else {
                    // В PvP оба проиграли по истечении таймера
                    pA.displayClientMessage(Component.literal("§c[ГУЛАГ] §fВремя вышло — оба бойца выбывают!"), false);
                    if (pB != null) pB.displayClientMessage(Component.literal("§c[ГУЛАГ] §fВремя вышло — оба бойца выбывают!"), false);
                    handleLoser(sl, pA, duel.testDuel);
                    if (pB != null) handleLoser(sl, pB, duel.testDuel);
                    cleanupDuel(sl, duel);
                }
            }
        }
    }

    private static void keepInsideCell(ServerPlayer p, boolean sideA) {
        double cx = arenaCenter.getX() + 0.5;
        double cy = arenaCenter.getY() + 1.05;
        double cz = arenaCenter.getZ() + (sideA ? -11.0 : 11.0) + 0.5;
        if (p.distanceToSqr(cx, cy, cz) > 2.2 * 2.2) {
            p.teleportTo(p.serverLevel(), cx, cy, cz, sideA ? 0.0F : 180.0F, 0.0F);
        }
    }

    private static void playDuelSound(ServerPlayer pA, ServerPlayer pB, net.minecraft.sounds.SoundEvent snd, float volume, float pitch) {
        PlayCutsceneSoundS2CPacket pkt = new PlayCutsceneSoundS2CPacket(snd, volume, pitch);
        if (pA != null) ModMessages.sendToPlayer(pkt, pA);
        if (pB != null) ModMessages.sendToPlayer(pkt, pB);
    }

    private static void syncDuelPlayers(ActiveDuel duel, ServerPlayer pA, ServerPlayer pB, int maxTicks) {
        String label = duel.loadout.getHudLabel();
        boolean isBoss = (duel.jailerBossUuid != null);
        String oppA = (pB != null) ? pB.getGameProfile().getName() : "ОХРАННИК ГУЛАГА";
        float flagA = duel.flagTicksA / (float) FLAG_CAPTURE_NEEDED;
        sendGulagSync(pA, duel.phase, Math.max(0, duel.timerTicks), maxTicks, true, isBoss, flagA, oppA, label);

        if (pB != null) {
            float flagB = duel.flagTicksB / (float) FLAG_CAPTURE_NEEDED;
            sendGulagSync(pB, duel.phase, Math.max(0, duel.timerTicks), maxTicks, false, false, flagB, pA.getGameProfile().getName(), label);
        }
    }

    private static void finishDuel(ServerLevel sl, ActiveDuel duel, ServerPlayer winner, ServerPlayer loser) {
        boolean isTest = duel.testDuel;
        cleanupDuel(sl, duel);

        if (winner != null) {
            releaseWinnerToSky(sl, winner,
                    "§a§l[ПОБЕДА В ГУЛАГЕ!] §fЛут возвращён + §a+$300 §f— высадка на парашюте!");
            for (ServerPlayer sp : sl.players()) {
                sp.displayClientMessage(Component.literal(
                        "§a[ГУЛАГ] §e" + winner.getGameProfile().getName() + " §fвыиграл ГУЛАГ и возвращается в бой!"), false);
            }
        }
        if (loser != null) {
            handleLoser(sl, loser, isTest);
        }
    }

    private static void releaseWinnerToSky(ServerLevel sl, ServerPlayer winner, String msg) {
        SavedLoot saved = SAVED_LOOT.get(winner.getUUID());
        boolean isTest = saved != null && saved.isTestMatch;
        double retX = (saved != null) ? saved.returnX : winner.getX();
        double retZ = (saved != null) ? saved.returnZ : winner.getZ();

        // 1. Возвращаем ВЕСЬ сохранённый лут игрока обратно!
        restoreSavedInventory(winner);
        sendGulagSync(winner, GSTATE_NONE, 0, 1, true, false, 0.0F, "", "");

        winner.setGameMode(GameType.SURVIVAL);
        winner.setCamera(winner);
        winner.setHealth(winner.getMaxHealth());
        winner.getFoodData().setFoodLevel(20);
        winner.removeAllEffects();

        if (!isTest) {
            TeamManager.grantGulagVictoryLife(sl, winner);
            TeamManager.giveCash(winner, 3); // +$300 награда за победу в ГУЛАГе!
        }

        // 2. Высадка высоко в небе внутри безопасной зоны с АВТО-ПАРАШЮТОМ!
        double dropX = retX;
        double dropZ = retZ;
        if (GasZoneManager.isActive()) {
            double[] safe = GasZoneManager.findSafePointInsideZone(sl);
            dropX = safe[0];
            dropZ = safe[2];
        }
        sl.getChunk(Mth.floor(dropX) >> 4, Mth.floor(dropZ) >> 4);
        int surfY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(dropX), Mth.floor(dropZ));
        double dropY = Math.min(sl.getMaxBuildHeight() - 12.0, surfY + 76.0);

        winner.teleportTo(sl, dropX, dropY, dropZ, winner.getYRot(), 15.0F);
        winner.setDeltaMovement(0.0, -0.15, 0.0);
        winner.hurtMarked = true;
        DropManager.deployAirRespawnWithParachute(winner);
        winner.playNotifySound(ModSounds.VICTORY_FANFARE.get(), SoundSource.AMBIENT, 0.85F, 1.1F);
        winner.displayClientMessage(Component.literal(msg), false);
    }

    private static void handleLoser(ServerLevel sl, ServerPlayer loser, boolean isTest) {
        SavedLoot saved = SAVED_LOOT.get(loser.getUUID());
        double retX = (saved != null) ? saved.returnX : loser.getX();
        double retY = (saved != null) ? saved.returnY : loser.getY();
        double retZ = (saved != null) ? saved.returnZ : loser.getZ();

        sendGulagSync(loser, GSTATE_NONE, 0, 1, true, false, 0.0F, "", "");
        loser.removeAllEffects();
        loser.setHealth(loser.getMaxHealth());

        if (isTest) {
            // В тестовом режиме (с тестового планшета) возвращаем инвентарь и переносим обратно с пояснением!
            restoreSavedInventory(loser);
            loser.teleportTo(sl, retX, retY + 0.5, retZ, loser.getYRot(), 0.0F);
            loser.displayClientMessage(Component.literal(
                    "§c[ТЕСТ ГУЛАГА] §fВы проиграли дуэль! В реальном матче вы бы стали Наблюдателем за тиммейтом (ваш лут возвращён)."), false);
            return;
        }

        // В реальном матче: проигравший ГУЛАГ (или не убивший Босса) становится Наблюдателем за тиммейтом!
        SAVED_LOOT.remove(loser.getUUID());
        loser.getInventory().clearContent();
        loser.inventoryMenu.broadcastChanges();
        TeamManager.markGulagEliminatedSpectator(sl, loser);
    }

    private static void cleanupDuel(ServerLevel sl, ActiveDuel duel) {
        if (duel.bossBar != null) duel.bossBar.removeAllPlayers();
        if (duel.jailerBossRef != null && !duel.jailerBossRef.isRemoved()) {
            duel.jailerBossRef.discard();
        } else if (duel.jailerBossUuid != null) {
            Entity be = sl.getEntity(duel.jailerBossUuid);
            if (be != null) be.discard();
        }
        setCellGates(sl, true);
        setCorridorDoors(sl, true);
        setOvertimeFlagVisual(sl, false);
        if (currentDuel == duel) currentDuel = null;
        soloWaitTicks = SOLO_BOSS_WAIT_TICKS;
    }

    public static void forceStopAll(ServerLevel sl) {
        if (currentDuel != null) {
            ActiveDuel d = currentDuel;
            cleanupDuel(sl, d);
        }
        WAIT_QUEUE.clear();
        for (UUID uid : new ArrayList<>(SAVED_LOOT.keySet())) {
            ServerPlayer sp = sl.getServer().getPlayerList().getPlayer(uid);
            SavedLoot saved = SAVED_LOOT.get(uid);
            if (sp != null && saved != null) {
                restoreSavedInventory(sp);
                sendGulagSync(sp, GSTATE_NONE, 0, 1, true, false, 0.0F, "", "");
                sp.setGameMode(GameType.SURVIVAL);
                sp.setCamera(sp);
                sp.teleportTo(sl, saved.returnX, saved.returnY + 0.5, saved.returnZ, sp.getYRot(), 0.0F);
            } else {
                SAVED_LOOT.remove(uid);
            }
        }
        soloWaitTicks = 0;
    }

    private static void sendGulagSync(ServerPlayer sp, int state, int timerTicks, int maxTicks,
                                      boolean sideA, boolean bossMode, float flagProg,
                                      String oppName, String weaponLabel) {
        ModMessages.sendToPlayer(new SyncGulagStateS2CPacket(
                state, timerTicks, maxTicks,
                arenaCenter.getX() + 0.5, arenaCenter.getY() + 1.0, arenaCenter.getZ() + 0.5,
                sideA, bossMode, flagProg, oppName, weaponLabel
        ), sp);
    }

    // =========================================================================
    // ПЕРЕХВАТ СМЕРТИ ВНУТРИ ГУЛАГА (БЕЗ НОКАУТА, БЕЗ ДРОПА, МГНОВЕННЫЙ РЕЗУЛЬТАТ!)
    // =========================================================================
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (currentDuel == null || activeLevel == null) return;

        // 1. Убит Босс-Охранник ГУЛАГа -> ПОБЕДА игрока!
        if (currentDuel.jailerBossUuid != null && event.getEntity().getUUID().equals(currentDuel.jailerBossUuid)) {
            ServerPlayer pA = activeLevel.getServer().getPlayerList().getPlayer(currentDuel.fighterA);
            finishDuel(activeLevel, currentDuel, pA, null);
            return;
        }

        // 2. Погиб один из бойцов ГУЛАГа -> отменяем ванильную смерть, мгновенно подводим итог!
        if (event.getEntity() instanceof ServerPlayer victim && isInGulag(victim.getUUID())) {
            event.setCanceled(true);
            victim.setHealth(victim.getMaxHealth());

            boolean isA = victim.getUUID().equals(currentDuel.fighterA);
            boolean isB = victim.getUUID().equals(currentDuel.fighterB);
            if (!isA && !isB) return;

            if (currentDuel.jailerBossUuid != null) {
                // Погиб от Босса-Охранника -> поражение -> Наблюдатель!
                finishDuel(activeLevel, currentDuel, null, victim);
            } else {
                UUID winId = isA ? currentDuel.fighterB : currentDuel.fighterA;
                ServerPlayer winner = (winId != null) ? activeLevel.getServer().getPlayerList().getPlayer(winId) : null;
                if (winner != null && !currentDuel.testDuel) {
                    TeamManager.recordKill(activeLevel, winner.getUUID(), victim);
                }
                finishDuel(activeLevel, currentDuel, winner, victim);
            }
        }
    }

    // Запрет ломать блоки и выкидывать оружие внутри ГУЛАГа
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() != null && isInGulag(event.getPlayer().getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onItemToss(ItemTossEvent event) {
        if (event.getPlayer() != null && isInGulag(event.getPlayer().getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && isInGulag(sp.getUUID())) {
            WAIT_QUEUE.remove(sp.getUUID());
            restoreSavedInventory(sp);
        }
    }

    // =========================================================================
    // АВТОМАТИЧЕСКАЯ ПОСТРОЙКА АРЕНЫ ГУЛАГА В СТИЛЕ ТЮРЕМНЫХ ДУШЕВЫХ ВЕРДАНСКА!
    // =========================================================================
    private static void ensureArenaReady(ServerLevel sl, ServerPlayer refPlayer) {
        if (useCustomBuilding) { autoArenaBuilt = true; return; }
        if (!autoArenaBuilt) {
            if (hasCustomArena) {
                int gx = arenaCenter.getX();
                int gz = arenaCenter.getZ();
                int gy = arenaCenter.getY();
                if (autoSurfaceY) {
                    sl.getChunk(gx >> 4, gz >> 4);
                    gy = Mth.clamp(sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz),
                            sl.getMinBuildHeight() + 8, sl.getMaxBuildHeight() - 24);
                    arenaCenter = new BlockPos(gx, gy, gz);
                }
                buildVerdanskGulagArena(sl, arenaCenter);
                autoArenaBuilt = true;
                TeamManager.broadcastTeams(sl);
                return;
            }
            int cx = GasZoneManager.hasCustomCenter ? Mth.floor(GasZoneManager.cfgCenterX) : refPlayer.blockPosition().getX();
            int cz = GasZoneManager.hasCustomCenter ? Mth.floor(GasZoneManager.cfgCenterZ) : refPlayer.blockPosition().getZ();
            int gx = cx + 68;
            int gz = cz + 68;
            sl.getChunk(gx >> 4, gz >> 4);
            int surfY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
            int ay = Mth.clamp(surfY, sl.getMinBuildHeight() + 8, sl.getMaxBuildHeight() - 24);
            arenaCenter = new BlockPos(gx, ay, gz);
            buildVerdanskGulagArena(sl, arenaCenter);
            autoArenaBuilt = true;
            TeamManager.broadcastTeams(sl);
        }
    }

    private static void buildVerdanskGulagArena(ServerLevel sl, BlockPos c) {
        int halfX = 10;
        int halfZ = 14;
        int height = 10;

        // Прогружаем чанки арены
        for (int dx = -halfX - 2; dx <= halfX + 2; dx += 12) {
            for (int dz = -halfZ - 2; dz <= halfZ + 2; dz += 12) {
                sl.getChunk((c.getX() + dx) >> 4, (c.getZ() + dz) >> 4);
            }
        }

        BlockState shell = Blocks.BEDROCK.defaultBlockState();
        BlockState floorA = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState floorB = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState wallA = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState wallB = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        BlockState wallMoss = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        BlockState cover = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        BlockState lantern = Blocks.LANTERN.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        // 1. Очистка и внешняя неразрушимая тюремная коробка + пол и крыша
        for (int x = -halfX; x <= halfX; x++) {
            for (int z = -halfZ; z <= halfZ; z++) {
                for (int y = 0; y <= height; y++) {
                    BlockPos p = c.offset(x, y, z);
                    boolean isEdge = (Math.abs(x) == halfX || Math.abs(z) == halfZ);
                    if (y == 0) {
                        sl.setBlock(p, ((x + z) & 1) == 0 ? floorA : floorB, 2);
                    } else if (y == height) {
                        sl.setBlock(p, shell, 2);
                    } else if (isEdge) {
                        BlockState w = ((x * 7 + y * 3 + z) % 5 == 0) ? wallMoss : (((x + z) % 3 == 0) ? wallB : wallA);
                        sl.setBlock(p, (y == 1 || y == height - 1) ? floorB : w, 2);
                    } else {
                        sl.setBlock(p, air, 2);
                    }
                }
            }
        }

        // 2. Симметричные бетонные душевые перегородки и укрытия (культовая планировка Верданска!)
        int[][] coverWalls = {
                // Центральные перегородки по бокам от флага
                {-4, -3, -4, 3}, {4, -3, 4, 3},
                // Боковые душевые кабинки (левый и правый фланги)
                {-8, -6, -6, -6}, {6, -6, 8, -6},
                {-8,  6, -6,  6}, {6,  6, 8,  6},
                // Передние укрытия перед стартовыми камерами
                {-3, -7, 3, -7}, {-3, 7, 3, 7}
        };
        for (int[] w : coverWalls) {
            for (int x = w[0]; x <= w[2]; x++) {
                for (int z = w[1]; z <= w[3]; z++) {
                    for (int y = 1; y <= 3; y++) {
                        // Небольшие проёмы-бойницы в центре передних стен
                        if (Math.abs(z) == 7 && Math.abs(x) <= 1 && y == 3) continue;
                        sl.setBlock(c.offset(x, y, z), (y == 3) ? floorB : cover, 2);
                    }
                }
            }
        }

        // 3. Две стартовые тюремные камеры (Z = -13..-10 и Z = +10..+13)
        for (int sign : new int[]{-1, 1}) {
            int gateZ = sign * 9;
            for (int x = -3; x <= 3; x++) {
                if (Math.abs(x) == 3) {
                    for (int z = sign * 10; z != sign * 14; z += sign) {
                        for (int y = 1; y <= 4; y++) sl.setBlock(c.offset(x, y, z), wallA, 2);
                    }
                }
                // Верхняя перемычка над воротами камеры
                sl.setBlock(c.offset(x, 4, gateZ), floorB, 2);
            }
            sl.setBlock(c.offset(0, 4, sign * 11), lantern, 2);
        }
        setCellGates(sl, true);

        // 4. Балкон зрителей наверху (Y = 5 пол, Y = 6 перила из железных решёток!) по периметру арены
        for (int x = -halfX + 1; x <= halfX - 1; x++) {
            for (int z = -halfZ + 1; z <= halfZ - 1; z++) {
                boolean onCatwalk = (Math.abs(x) >= halfX - 2 || Math.abs(z) >= halfZ - 2);
                boolean innerRail = (Math.abs(x) == halfX - 2 && Math.abs(z) <= halfZ - 2)
                        || (Math.abs(z) == halfZ - 2 && Math.abs(x) <= halfX - 2);
                if (onCatwalk) {
                    sl.setBlock(c.offset(x, 5, z), floorB, 2);
                    if (innerRail) {
                        sl.setBlock(c.offset(x, 6, z), bars, 2);
                    }
                }
            }
        }

        // 5. Атмосферное тюремное освещение сверху
        for (int x : new int[]{-6, 0, 6}) {
            for (int z : new int[]{-8, 0, 8}) {
                sl.setBlock(c.offset(x, height - 1, z), lantern, 2);
            }
        }
        // Пьедестал флага захвата в центре арены
        sl.setBlock(c.offset(0, 0, 0), Blocks.GOLD_BLOCK.defaultBlockState(), 2);

        // 6. ВНЕШНИЙ ОБЛИК КРЕПОСТИ ГУЛАГ НА КАРТЕ: 4 угловые сторожевые вышки с красными маячками!
        BlockState darkConcrete = Blocks.GRAY_CONCRETE.defaultBlockState();
        BlockState redLamp = Blocks.REDSTONE_BLOCK.defaultBlockState();
        BlockState fence = Blocks.IRON_BARS.defaultBlockState();
        for (int tx : new int[]{-halfX, halfX}) {
            for (int tz : new int[]{-halfZ, halfZ}) {
                int inX = tx < 0 ? 1 : -1;
                int inZ = tz < 0 ? 1 : -1;
                for (int y = height + 1; y <= height + 5; y++) {
                    sl.setBlock(c.offset(tx, y, tz), darkConcrete, 2);
                    sl.setBlock(c.offset(tx + inX, y, tz), (y >= height + 3) ? fence : wallA, 2);
                    sl.setBlock(c.offset(tx, y, tz + inZ), (y >= height + 3) ? fence : wallA, 2);
                }
                sl.setBlock(c.offset(tx, height + 6, tz), redLamp, 2);
            }
        }
        // Тюремный парапет по краю крыши крепости
        for (int x = -halfX; x <= halfX; x++) {
            sl.setBlock(c.offset(x, height + 1, -halfZ), (x % 2 == 0) ? darkConcrete : fence, 2);
            sl.setBlock(c.offset(x, height + 1,  halfZ), (x % 2 == 0) ? darkConcrete : fence, 2);
        }
        for (int z = -halfZ; z <= halfZ; z++) {
            sl.setBlock(c.offset(-halfX, height + 1, z), (z % 2 == 0) ? darkConcrete : fence, 2);
            sl.setBlock(c.offset( halfX, height + 1, z), (z % 2 == 0) ? darkConcrete : fence, 2);
        }

        // 7. СЕВЕРНЫЙ И ЮЖНЫЙ ТЮРЕМНЫЕ КОРИДОРЫ КОНВОЯ (z = -27..-14 и z = +14..+27) ДЛЯ КАТ-СЦЕНЫ ОТ 1-ГО ЛИЦА!
        for (int sign : new int[]{-1, 1}) {
            // Прогружаем чанки коридора
            sl.getChunk((c.getX()) >> 4, (c.getZ() + sign * 25) >> 4);
            for (int dist = 15; dist <= 27; dist++) {
                int z = sign * dist;
                for (int x = -5; x <= 5; x++) {
                    for (int y = 0; y <= 5; y++) {
                        BlockPos p = c.offset(x, y, z);
                        boolean outerWall = (Math.abs(x) == 5 || dist == 27);
                        boolean cellDivider = (Math.abs(x) == 3);
                        if (y == 0) {
                            sl.setBlock(p, ((x + z) & 1) == 0 ? floorA : floorB, 2);
                        } else if (y == 5) {
                            sl.setBlock(p, (Math.abs(x) <= 2 && dist % 3 == 0) ? floorB : shell, 2);
                        } else if (outerWall) {
                            sl.setBlock(p, ((x + y + z) % 3 == 0) ? wallB : wallA, 2);
                        } else if (cellDivider) {
                            // Боковые тюремные камеры за железными решётками вдоль всего коридора конвоя!
                            boolean pillar = (dist % 4 == 0);
                            sl.setBlock(p, (pillar || y == 4) ? wallA : bars, 2);
                        } else if (Math.abs(x) <= 2) {
                            // Свободный проход коридора шириной 5 блоков (x = -2..+2) + бетонные арки на потолке!
                            if (y == 4 && dist % 4 == 0) {
                                sl.setBlock(p, floorB, 2);
                            } else {
                                sl.setBlock(p, air, 2);
                            }
                        } else {
                            // Пустые боковые камеры слева и справа за решётками
                            sl.setBlock(p, air, 2);
                        }
                    }
                }
                // Атмосферные тюремные фонари в коридоре каждые 4 блока
                if (dist % 4 == 2 && dist <= 26) {
                    sl.setBlock(c.offset(0, 4, z), lantern, 2);
                }
            }
            // Входной портал из коридора в стартовую камеру ГУЛАГа (z = ±14, x = -1..+1, y = 1..3)
            int doorZ = sign * 14;
            for (int x = -2; x <= 2; x++) {
                sl.setBlock(c.offset(x, 4, doorZ), floorB, 2);
            }
        }
        setCorridorDoors(sl, true);
    }

    private static void setCorridorDoors(ServerLevel sl, boolean closed) {
        if (useCustomBuilding) return;
        BlockState st = closed ? Blocks.IRON_BARS.defaultBlockState() : Blocks.AIR.defaultBlockState();
        for (int sign : new int[]{-1, 1}) {
            int doorZ = sign * 14;
            for (int x = -1; x <= 1; x++) {
                for (int y = 1; y <= 3; y++) {
                    sl.setBlock(arenaCenter.offset(x, y, doorZ), st, 3);
                }
            }
        }
    }

    private static void setCellGates(ServerLevel sl, boolean closed) {
        if (useCustomBuilding) return;
        BlockState st = closed ? Blocks.IRON_BARS.defaultBlockState() : Blocks.AIR.defaultBlockState();
        for (int sign : new int[]{-1, 1}) {
            int gateZ = sign * 9;
            for (int x = -2; x <= 2; x++) {
                for (int y = 1; y <= 3; y++) {
                    sl.setBlock(arenaCenter.offset(x, y, gateZ), st, 3);
                }
            }
        }
    }

    private static void setOvertimeFlagVisual(ServerLevel sl, boolean active) {
        if (useCustomBuilding) return;
        sl.setBlock(arenaCenter.offset(0, 1, 0), active ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
        sl.setBlock(arenaCenter.offset(0, 2, 0), active ? Blocks.REDSTONE_TORCH.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
    }
}
