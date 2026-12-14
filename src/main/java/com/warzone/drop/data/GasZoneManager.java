package com.warzone.drop.data;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.entity.DropPlaneEntity;
import com.warzone.drop.entity.GasMissileEntity;
import com.warzone.drop.item.GasMaskItem;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.SyncGasMaskAnimS2CPacket;
import com.warzone.drop.network.SyncGasZoneS2CPacket;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Серверный генератор газовой зоны (Warzone v2.1.0):
 * - Без искусственных ограничений по дистанции, радиусу, времени ожидания/сужения и урону!
 * - Автоматическое надевание Противогаза взамен шлема при входе в газ (с характерным звуком и анимацией)
 *   и автоматическое снятие с возвратом прежнего шлема при выходе из газа!
 * - Плавная передача параметров сужения на клиент для 60+ FPS анимации.
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class GasZoneManager {
    private static final String AUTO_MASK_KEY = "wz_mask_auto_equipped";
    private static final String SAVED_HELMET_KEY = "wz_saved_helmet";
    private static final String OUT_GAS_TICKS_KEY = "wz_out_of_gas_ticks";

    public static boolean hasCustomCenter = false;
    public static double cfgCenterX = 0.0;
    public static double cfgCenterZ = 0.0;
    private static final Map<UUID, Integer> RESPAWN_GAS_GRACE = new HashMap<>();
    private static final Random RESPAWN_RNG = new Random();
    private static final List<double[]> RECENT_RESPAWNS = new ArrayList<>(); // {x, z, gameTime}
    public static float cfgStartRadius = 260.0F;
    public static float cfgFinalRadius = 0.0F;
    public static int cfgTotalStages = 4;
    public static int cfgWaitSeconds = 35;
    public static final int MAX_STAGES = 30;
    public static int cfgShrinkSeconds = 30;
    public static final int[] cfgStageShrinkSeconds = new int[MAX_STAGES];
    public static float cfgBaseDamage = 1.0F;

    static {
        Arrays.fill(cfgStageShrinkSeconds, 30);
    }

    private static boolean active = false;
    private static ServerLevel activeLevel = null;
    private static double centerX = 0.0;
    private static double centerZ = 0.0;
    private static float currentRadius = 260.0F;
    private static float stageStartRadius = 260.0F;
    private static float stageTargetRadius = 180.0F;
    private static int currentStage = 1;
    private static int totalStages = 4;
    private static boolean shrinking = false;
    private static boolean zoneFinished = false;
    private static int stageTimerTicks = 0;
    private static int stageMaxTicks = 1;
    private static float baseDamage = 1.0F;
    private static int waitTicks = 700;
    private static int shrinkTicks = 600;
    private static final int[] activeStageShrinkTicks = new int[MAX_STAGES];
    private static int syncCounter = 0;

    public static boolean isActive() { return active; }
    public static boolean isZoneFinished() { return zoneFinished; }
    public static double getCenterX() { return centerX; }
    public static double getCenterZ() { return centerZ; }
    public static float getCurrentRadius() { return currentRadius; }
    /**
     * На крайних (финальных) фазах зоны фильтр противогаза расходуется вдвое быстрее (ровно 1 минута вместо 2)!
     */
    public static boolean isLatePhaseFastDrain() {
        if (!active) return false;
        if (zoneFinished) return true;
        return totalStages >= 2 && currentStage >= totalStages - 1;
    }

    public static boolean isLastStageForGulagClose() {
        if (!active) return false;
        if (zoneFinished) return true;
        int closeAt = (totalStages >= 4) ? (totalStages - 1) : totalStages;
        return currentStage >= closeAt && totalStages >= 2;
    }

    public static int getStageShrinkSeconds(int stageIdx0) {
        if (stageIdx0 < 0 || stageIdx0 >= MAX_STAGES) return cfgShrinkSeconds;
        return Math.max(1, cfgStageShrinkSeconds[stageIdx0]);
    }

    public static int[] copyStageShrinkSeconds(int stagesCount) {
        int n = Mth.clamp(stagesCount, 1, MAX_STAGES);
        int[] out = new int[n];
        for (int i = 0; i < n; i++) out[i] = getStageShrinkSeconds(i);
        return out;
    }

    public static void updateConfig(double cx, double cz, float startR, float finalR, int stages,
                                    int waitSec, int[] stageShrinkSecs, float baseDmg) {
        hasCustomCenter = true;
        cfgCenterX = cx;
        cfgCenterZ = cz;
        cfgStartRadius = Math.max(5.0F, startR);
        cfgFinalRadius = Mth.clamp(finalR, 0.0F, cfgStartRadius);
        cfgTotalStages = Mth.clamp(stages, 1, MAX_STAGES);
        cfgWaitSeconds = Math.max(1, waitSec);
        if (stageShrinkSecs != null && stageShrinkSecs.length > 0) {
            for (int i = 0; i < MAX_STAGES; i++) {
                int val = (i < stageShrinkSecs.length) ? stageShrinkSecs[i] : stageShrinkSecs[stageShrinkSecs.length - 1];
                cfgStageShrinkSeconds[i] = Math.max(1, val);
            }
            cfgShrinkSeconds = cfgStageShrinkSeconds[0];
        }
        cfgBaseDamage = Math.max(0.1F, baseDmg);
    }

    public static void startConfiguredZone(ServerLevel level, double fallbackX, double fallbackZ) {
        double cx = hasCustomCenter ? cfgCenterX : fallbackX;
        double cz = hasCustomCenter ? cfgCenterZ : fallbackZ;
        startZone(level, cx, cz, cfgStartRadius, cfgFinalRadius, cfgTotalStages, cfgWaitSeconds,
                copyStageShrinkSeconds(cfgTotalStages), cfgBaseDamage);
    }

    public static void startZone(ServerLevel level, double cx, double cz, float startR, float finalR,
                                 int stages, int waitSec, int[] stageShrinkSecs, float baseDmg) {
        updateConfig(cx, cz, startR, finalR, stages, waitSec, stageShrinkSecs, baseDmg);

        active = true;
        zoneFinished = false;
        activeLevel = level;
        centerX = cx;
        centerZ = cz;
        currentRadius = cfgStartRadius;
        totalStages = cfgTotalStages;
        waitTicks = cfgWaitSeconds * 20;
        for (int i = 0; i < MAX_STAGES; i++) {
            activeStageShrinkTicks[i] = getStageShrinkSeconds(i) * 20;
        }
        shrinkTicks = activeStageShrinkTicks[0];
        baseDamage = cfgBaseDamage;

        beginStage(1);
        broadcastZone(level);

        for (ServerPlayer sp : level.players()) {
            sp.displayClientMessage(Component.literal(
                    String.format("§a[ГАЗОВАЯ ЗОНА АКТИВНА] §fСтадия 1/%d | Радиус: %.0fм | Урон: %.1f HP/с",
                            totalStages, currentRadius, getCurrentDamage())), true);
        }
    }

    private static void beginStage(int stage) {
        currentStage = stage;
        shrinking = false;
        stageStartRadius = currentRadius;
        if (stage >= totalStages) {
            stageTargetRadius = cfgFinalRadius;
        } else {
            float progress = (float) stage / (float) totalStages;
            stageTargetRadius = Mth.lerp(progress, cfgStartRadius, cfgFinalRadius);
        }
        stageMaxTicks = waitTicks;
        stageTimerTicks = waitTicks;
    }

    public static void stopZone(ServerLevel level) {
        active = false;
        zoneFinished = false;
        activeLevel = null;
        if (level != null) {
            for (ServerPlayer sp : level.players()) {
                tryAutoUnequipGasMask(sp, true);
            }
            broadcastZone(level);
        }
    }

    public static double getDamageMultiplier() {
        return Math.pow(2.0, Math.min(20, Math.max(0, currentStage - 1)));
    }

    public static float getCurrentDamage() {
        return (float) (baseDamage * getDamageMultiplier());
    }

    /**
     * Автоматически надевает рабочий противогаз из инвентаря взамен текущего шлема!
     */
    public static boolean tryAutoEquipGasMask(ServerPlayer player) {
        ItemStack currentHead = player.getItemBySlot(EquipmentSlot.HEAD);
        if (GasMaskItem.hasWorkingFilter(currentHead)) return true;

        int maskSlot = -1;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack inv = player.getInventory().getItem(i);
            if (GasMaskItem.hasWorkingFilter(inv)) {
                maskSlot = i;
                break;
            }
        }
        if (maskSlot < 0) return false;

        // Сохраняем текущий шлем игрока в NBT, чтобы вернуть его при выходе из газа!
        CompoundTag pData = player.getPersistentData();
        if (!pData.getBoolean(AUTO_MASK_KEY)) {
            if (!currentHead.isEmpty() && !currentHead.is(ModItems.GAS_MASK.get())) {
                pData.put(SAVED_HELMET_KEY, currentHead.save(new CompoundTag()));
            } else {
                pData.remove(SAVED_HELMET_KEY);
            }
        } else if (!currentHead.isEmpty() && currentHead.is(ModItems.GAS_MASK.get())) {
            // Если на голове был сломанный противогаз — вернём его в инвентарь
            ItemStack broken = currentHead.copy();
            if (!player.getInventory().add(broken)) player.drop(broken, false);
        }

        ItemStack freshMask = player.getInventory().getItem(maskSlot).copy();
        player.getInventory().setItem(maskSlot, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, freshMask);
        pData.putBoolean(AUTO_MASK_KEY, true);
        pData.putInt(OUT_GAS_TICKS_KEY, 0);

        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.GAS_MASK_ON.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        ModMessages.sendToPlayer(new SyncGasMaskAnimS2CPacket(true), player);
        player.displayClientMessage(Component.literal("§a[ПРОТИВОГАЗ НАДЕТ АВТОМАТИЧЕСКИ] §7Фильтр: " + GasMaskItem.formatTime(GasMaskItem.getFilterTicks(freshMask))), true);
        return true;
    }

    /**
     * Автоматически снимает противогаз с головы и возвращает прежний шлем при выходе из газа!
     */
    public static void tryAutoUnequipGasMask(ServerPlayer player, boolean immediate) {
        CompoundTag pData = player.getPersistentData();
        if (!pData.getBoolean(AUTO_MASK_KEY)) return;

        if (!immediate) {
            int outTicks = pData.getInt(OUT_GAS_TICKS_KEY) + 1;
            pData.putInt(OUT_GAS_TICKS_KEY, outTicks);
            if (outTicks < 25) return; // 1.25 сек задержка, чтобы не мигало на самой границе
        }

        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack restoredHelmet = pData.contains(SAVED_HELMET_KEY)
                ? ItemStack.of(pData.getCompound(SAVED_HELMET_KEY))
                : ItemStack.EMPTY;

        if (head.is(ModItems.GAS_MASK.get())) {
            ItemStack maskBack = head.copy();
            player.setItemSlot(EquipmentSlot.HEAD, restoredHelmet);
            if (!player.getInventory().add(maskBack)) {
                player.drop(maskBack, false);
            }
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.GAS_MASK_OFF.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            ModMessages.sendToPlayer(new SyncGasMaskAnimS2CPacket(false), player);
            player.displayClientMessage(Component.literal("§7[ПРОТИВОГАЗ СНЯТ] §fШлем возвращён на место."), true);
        } else if (!restoredHelmet.isEmpty()) {
            // Игрок сам снял противогаз вручную — безопасно возвращаем сохранённый шлем в инвентарь
            if (!player.getInventory().add(restoredHelmet)) {
                player.drop(restoredHelmet, false);
            }
        }

        pData.putBoolean(AUTO_MASK_KEY, false);
        pData.remove(SAVED_HELMET_KEY);
        pData.putInt(OUT_GAS_TICKS_KEY, 0);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !active || activeLevel == null) return;

        if (!zoneFinished) {
            if (stageTimerTicks > 0) stageTimerTicks--;

            if (!shrinking) {
                if (stageTimerTicks <= 0) {
                    if (currentRadius <= cfgFinalRadius + 0.01F) {
                        currentRadius = cfgFinalRadius;
                        stageStartRadius = cfgFinalRadius;
                        stageTargetRadius = cfgFinalRadius;
                        shrinking = false;
                        zoneFinished = true;
                        stageTimerTicks = 0;
                        broadcastZone(activeLevel);
                    } else {
                        shrinking = true;
                        int stageIdx = Mth.clamp(currentStage - 1, 0, MAX_STAGES - 1);
                        int curShrinkTicks = Math.max(20, activeStageShrinkTicks[stageIdx]);
                        stageMaxTicks = curShrinkTicks;
                        stageTimerTicks = curShrinkTicks;
                        broadcastZone(activeLevel);
                        for (ServerPlayer sp : activeLevel.players()) {
                            sp.playNotifySound(ModSounds.RED_BEEP.get(), SoundSource.AMBIENT, 0.9F, 0.75F);
                            sp.displayClientMessage(Component.literal(
                                    String.format("§c[ГАЗ НАСТУПАЕТ!] §fСтадия %d/%d — урон §e×%.0f (%.1f HP/с)!",
                                            currentStage, totalStages, getDamageMultiplier(), getCurrentDamage())), true);
                        }
                    }
                }
            } else {
                float progress = 1.0F - (stageTimerTicks / (float) Math.max(1, stageMaxTicks));
                currentRadius = Math.max(cfgFinalRadius, Mth.lerp(Mth.clamp(progress, 0.0F, 1.0F), stageStartRadius, stageTargetRadius));

                if (stageTimerTicks <= 0 || currentRadius <= cfgFinalRadius + 0.01F) {
                    currentRadius = (currentStage >= totalStages) ? cfgFinalRadius : stageTargetRadius;
                    if (currentStage < totalStages && currentRadius > cfgFinalRadius + 0.01F) {
                        beginStage(currentStage + 1);
                        broadcastZone(activeLevel);
                        int bonusStacks = (currentStage >= 4) ? 2 : 1; // +$100 на ранних фазах, +$200 на поздних!
                        for (ServerPlayer sp : activeLevel.players()) {
                            boolean getsBonus = sp.isAlive() && !sp.isSpectator() && !GulagManager.isInGulag(sp.getUUID());
                            if (getsBonus) TeamManager.giveCash(sp, bonusStacks);
                            sp.displayClientMessage(Component.literal(
                                    String.format("§e[СТАДИЯ %d/%d]%s §fУрон газа: §c×%.0f (%.1f HP/с)!",
                                            currentStage, totalStages,
                                            getsBonus ? (" §a+$" + (bonusStacks * 100) + "§e") : "",
                                            getDamageMultiplier(), getCurrentDamage())), true);
                        }
                    } else {
                        // Полная остановка на финальном радиусе — больше никогда не пульсирует!
                        currentRadius = cfgFinalRadius;
                        stageStartRadius = cfgFinalRadius;
                        stageTargetRadius = cfgFinalRadius;
                        shrinking = false;
                        zoneFinished = true;
                        stageTimerTicks = 0;
                        broadcastZone(activeLevel);
                        for (ServerPlayer sp : activeLevel.players()) {
                            boolean getsBonus = sp.isAlive() && !sp.isSpectator() && !GulagManager.isInGulag(sp.getUUID());
                            if (getsBonus) TeamManager.giveCash(sp, 2); // +$200 за выход в финальный круг!
                            sp.displayClientMessage(Component.literal(
                                    String.format("§a[ЗОНА ОСТАНОВИЛАСЬ]%s §fФинальный радиус: %.0fм!",
                                            getsBonus ? " §a+$200" : "", currentRadius)), true);
                        }
                    }
                }
            }
        }

        for (ServerPlayer sp : activeLevel.players()) {
            boolean inGulagSafe = GulagManager.isInGulag(sp.getUUID())
                    || GulagManager.isInsideGulagLocation(sp.getX(), sp.getY(), sp.getZ());
            if (sp.isSpectator() || sp.getVehicle() instanceof DropPlaneEntity || inGulagSafe) {
                tryAutoUnequipGasMask(sp, true);
                continue;
            }

            int grace = RESPAWN_GAS_GRACE.getOrDefault(sp.getUUID(), 0);
            if (grace > 0) {
                if (grace == 1) RESPAWN_GAS_GRACE.remove(sp.getUUID());
                else RESPAWN_GAS_GRACE.put(sp.getUUID(), grace - 1);
                continue;
            }
            double dist = Math.hypot(sp.getX() - centerX, sp.getZ() - centerZ);
            if (dist > currentRadius) {
                sp.getPersistentData().putInt(OUT_GAS_TICKS_KEY, 0);

                if (sp.tickCount % 4 == 0) {
                    activeLevel.sendParticles(GasMissileEntity.TOXIC_GREEN,
                            sp.getX(), sp.getY() + 1.0, sp.getZ(), 3, 1.6, 1.0, 1.6, 0.01);
                }

                // Автоматически надеваем противогаз взамен шлема при входе в газ!
                ItemStack head = sp.getItemBySlot(EquipmentSlot.HEAD);
                if (!GasMaskItem.hasWorkingFilter(head)) {
                    tryAutoEquipGasMask(sp);
                    head = sp.getItemBySlot(EquipmentSlot.HEAD);
                }

                if (GasMaskItem.hasWorkingFilter(head)) {
                    if (!sp.isCreative()) {
                        int prevLeft = GasMaskItem.getFilterTicks(head);
                        int drain = isLatePhaseFastDrain() ? 2 : 1; // На крайних фазах 1:00 вместо 2:00!
                        int left = Math.max(0, prevLeft - drain);
                        GasMaskItem.setFilterTicks(head, left);
                        int warnAt = 300 * drain; // Предупреждение ровно за 15 реальных секунд
                        if (prevLeft > warnAt && left <= warnAt) {
                            sp.displayClientMessage(Component.literal("§e[ПРОТИВОГАЗ] §fОсталось 15 секунд фильтра!"
                                    + (drain > 1 ? " §c(Токсичный газ ×2)" : "")), true);
                        } else if (prevLeft > 0 && left == 0) {
                            activeLevel.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                                    ModSounds.FILTER_BREAK.get(), SoundSource.PLAYERS, 1.0F, 0.9F);
                            sp.displayClientMessage(Component.literal("§c[ФИЛЬТР СЛОМАН!] §fЗамените фильтр противогаза!"), true);
                        }
                    }
                } else if (!sp.isCreative()) {
                    if (sp.tickCount % 20 == 0) {
                        sp.hurt(activeLevel.damageSources().magic(), getCurrentDamage());
                        activeLevel.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                                ModSounds.GAS_HISS.get(), SoundSource.PLAYERS, 0.65F, 0.85F);
                    }
                }
            } else {
                // Вышел в безопасную зону — автоматически снимаем противогаз и возвращаем шлем!
                tryAutoUnequipGasMask(sp, false);
            }
        }

        syncCounter++;
        if (syncCounter >= 10) {
            syncCounter = 0;
            broadcastZone(activeLevel);
        }
    }

    private static void broadcastZone(ServerLevel level) {
        SyncGasZoneS2CPacket pkt = new SyncGasZoneS2CPacket(
                active, centerX, centerZ, currentRadius, stageStartRadius, stageTargetRadius,
                currentStage, totalStages, shrinking, zoneFinished, stageTimerTicks, stageMaxTicks, baseDamage
        );
        for (ServerPlayer sp : level.players()) {
            ModMessages.sendToPlayer(pkt, sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            if (!active) tryAutoUnequipGasMask(sp, true);
            ModMessages.sendToPlayer(new SyncGasZoneS2CPacket(
                    active, centerX, centerZ, currentRadius, stageStartRadius, stageTargetRadius,
                    currentStage, totalStages, shrinking, zoneFinished, stageTimerTicks, stageMaxTicks, baseDamage
            ), sp);
        }
    }


    /**
     * Случайное безопасное возрождение внутри зоны вдали от остальных игроков (v3.7.2):
     * - ВСЕГДА выбирает новую случайную точку по всей площади безопасного круга (а не центр / спавн мира!),
     * - Держит дистанцию от всех живых игроков и от недавних точек спавна (даже если умерли одновременно!).
     */
    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!active || activeLevel == null) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (TeamManager.isEliminatedSpectator(sp.getUUID()) || GulagManager.isInGulag(sp.getUUID())
                || GulagManager.isInsideGulagLocation(sp.getX(), sp.getY(), sp.getZ())) return;

        // Сразу синхронизируем состояние зоны новому клиенту после респавна
        ModMessages.sendToPlayer(new SyncGasZoneS2CPacket(
                active, centerX, centerZ, currentRadius, stageStartRadius, stageTargetRadius,
                currentStage, totalStages, shrinking, zoneFinished, stageTimerTicks, stageMaxTicks, baseDamage
        ), sp);

        // Даём 4 секунды краткой защиты от газа при возрождении
        RESPAWN_GAS_GRACE.put(sp.getUUID(), 80);

        double[] safeCoords = findSafePointInsideZoneAwayFromPlayers(activeLevel, sp);
        double sx = safeCoords[0];
        double sy = safeCoords[1];
        double sz = safeCoords[2];

        // Телепортируем сразу в выбранную случайную безопасную точку и подтверждаем на следующем тике!
        sp.teleportTo(activeLevel, sx, sy, sz, sp.getYRot(), sp.getXRot());
        sp.fallDistance = 0.0F;
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 2, false, false, true));

        activeLevel.getServer().execute(() -> {
            if (sp.isAlive() && active && activeLevel != null
                    && !TeamManager.isEliminatedSpectator(sp.getUUID())
                    && !GulagManager.isInGulag(sp.getUUID())) {
                double movedFromTarget = Math.hypot(sp.getX() - sx, sp.getZ() - sz);
                if (sp.level() != activeLevel || movedFromTarget > 3.5) {
                    sp.teleportTo(activeLevel, sx, sy, sz, sp.getYRot(), sp.getXRot());
                    sp.fallDistance = 0.0F;
                }
                sp.displayClientMessage(Component.literal("§a[ВОЗРОЖДЕНИЕ] §fСлучайная безопасная точка в зоне (вдали от игроков)!"), true);
            }
        });
    }

    public static double[] findSafePointInsideZone(ServerLevel level) {
        return findSafePointInsideZoneAwayFromPlayers(level, null);
    }

    public static double[] findSafePointInsideZoneAwayFromPlayers(ServerLevel level, ServerPlayer respawning) {
        long nowTick = level.getGameTime();
        RECENT_RESPAWNS.removeIf(entry -> (nowTick - (long) entry[2]) > 200L);

        // Собираем координаты всех остальных живых игроков (кроме ГУЛАГа и наблюдателей) + недавних спавнов
        List<double[]> avoidPoints = new ArrayList<>();
        for (ServerPlayer other : level.players()) {
            if (respawning != null && other.getUUID().equals(respawning.getUUID())) continue;
            if (!other.isAlive() || other.isSpectator()) continue;
            if (GulagManager.isInGulag(other.getUUID()) || GulagManager.isInsideGulagLocation(other.getX(), other.getY(), other.getZ())) continue;
            avoidPoints.add(new double[]{other.getX(), other.getZ()});
        }
        for (double[] recent : RECENT_RESPAWNS) {
            avoidPoints.add(new double[]{recent[0], recent[1]});
        }

        double maxSpawnR;
        if (currentRadius > 20.0F) {
            maxSpawnR = Math.min(currentRadius * 0.85, currentRadius - 10.0);
        } else if (currentRadius > 6.0F) {
            maxSpawnR = currentRadius * 0.70;
        } else {
            maxSpawnR = Math.max(0.0, currentRadius * 0.50);
        }

        // Целевая безопасная дистанция от других игроков (пропорциональна размеру круга, до 56 блоков!)
        double targetMinDist = Mth.clamp(currentRadius * 0.38, 12.0, 56.0);
        double targetMinDistSq = targetMinDist * targetMinDist;

        List<double[]> idealCandidates = new ArrayList<>();
        double[] farthestFallback = null;
        double farthestDistSq = -1.0;

        for (int attempt = 0; attempt < 40; attempt++) {
            double angle = RESPAWN_RNG.nextDouble() * Math.PI * 2.0;
            // sqrt(rand) даёт равномерный разброс по всей площади круга без сваливания в центр!
            double r = Math.sqrt(RESPAWN_RNG.nextDouble()) * maxSpawnR;
            int bx = Mth.floor(centerX + Math.cos(angle) * r);
            int bz = Mth.floor(centerZ + Math.sin(angle) * r);

            level.getChunk(bx >> 4, bz >> 4);
            int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
            if (surfaceY <= level.getMinBuildHeight() + 2 || surfaceY >= level.getMaxBuildHeight() - 4) continue;

            double cx = bx + 0.5;
            double cy = surfaceY + 0.25;
            double cz = bz + 0.5;

            if (GulagManager.isInsideGulagLocation(cx, cy, cz)) continue;

            BlockPos groundPos = new BlockPos(bx, surfaceY - 1, bz);
            BlockState groundSt = level.getBlockState(groundPos);
            if (!groundSt.getFluidState().isEmpty() || groundSt.isAir()
                    || groundSt.is(Blocks.LAVA) || groundSt.is(Blocks.MAGMA_BLOCK)
                    || groundSt.is(Blocks.CACTUS) || groundSt.is(BlockTags.LEAVES)) {
                continue;
            }
            BlockPos feetPos = new BlockPos(bx, surfaceY, bz);
            if (!level.getBlockState(feetPos).getFluidState().isEmpty()) continue;

            double minDistSq = Double.MAX_VALUE;
            for (double[] ap : avoidPoints) {
                double dx = cx - ap[0];
                double dz = cz - ap[1];
                double dSq = dx * dx + dz * dz;
                if (dSq < minDistSq) minDistSq = dSq;
            }

            double[] pt = new double[]{cx, cy, cz};
            if (minDistSq >= targetMinDistSq) {
                idealCandidates.add(pt);
                if (idealCandidates.size() >= 8) break;
            }
            if (minDistSq > farthestDistSq) {
                farthestDistSq = minDistSq;
                farthestFallback = pt;
            }
        }

        double[] chosen;
        if (!idealCandidates.isEmpty()) {
            chosen = idealCandidates.get(RESPAWN_RNG.nextInt(idealCandidates.size()));
        } else if (farthestFallback != null) {
            chosen = farthestFallback;
        } else {
            int cx = Mth.floor(centerX);
            int cz = Mth.floor(centerZ);
            level.getChunk(cx >> 4, cz >> 4);
            int cy = Math.max(level.getMinBuildHeight() + 10, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz));
            chosen = new double[]{cx + 0.5, cy + 0.5, cz + 0.5};
        }

        RECENT_RESPAWNS.add(new double[]{chosen[0], chosen[2], (double) nowTick});
        return chosen;
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            tryAutoUnequipGasMask(sp, true);
            RESPAWN_GAS_GRACE.remove(sp.getUUID());
        }
    }
}
