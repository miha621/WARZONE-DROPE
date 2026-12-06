package com.warzone.drop.data;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.entity.DropPlaneEntity;
import com.warzone.drop.entity.GasMissileEntity;
import com.warzone.drop.item.GasMaskItem;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.SyncGasZoneS2CPacket;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Серверный генератор сужающейся газовой зоны (Warzone):
 * - Все параметры настраиваются до старта (центр, начальный радиус, кол-во стадий,
 *   время ожидания, длительность сужения и базовый урон).
 * - На каждой новой стадии урон за зоной СТРОГО УДВАИВАЕТСЯ: x1 -> x2 -> x4 -> x8 -> x16 -> x32!
 * - Если у игрока есть Противогаз с рабочим фильтром (2 мин = 2400 тиков), он защищает от газа,
 *   расходуя фильтр; при 0 тиков фильтр ломается и игрок начинает получать урон.
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class GasZoneManager {
    // Настраиваемые параметры по умолчанию (меняются через Генератор зоны)
    public static double cfgCenterX = 0.0;
    public static double cfgCenterZ = 0.0;
    public static float cfgStartRadius = 260.0F;
    public static int cfgTotalStages = 4;
    public static int cfgWaitSeconds = 35;
    public static int cfgShrinkSeconds = 30;
    public static float cfgBaseDamage = 1.0F; // HP/сек на 1 стадии (далее x2, x4, x8...)

    // Текущее состояние активной зоны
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
    private static int stageTimerTicks = 0;
    private static int stageMaxTicks = 1;
    private static float baseDamage = 1.0F;
    private static int waitTicks = 700;
    private static int shrinkTicks = 600;
    private static int syncCounter = 0;

    public static boolean isActive() { return active; }

    public static void updateConfig(double cx, double cz, float startR, int stages, int waitSec, int shrinkSec, float baseDmg) {
        cfgCenterX = cx;
        cfgCenterZ = cz;
        cfgStartRadius = Mth.clamp(startR, 60.0F, 800.0F);
        cfgTotalStages = Mth.clamp(stages, 2, 6);
        cfgWaitSeconds = Mth.clamp(waitSec, 5, 300);
        cfgShrinkSeconds = Mth.clamp(shrinkSec, 10, 180);
        cfgBaseDamage = Mth.clamp(baseDmg, 0.5F, 5.0F);
    }

    public static void startConfiguredZone(ServerLevel level, double fallbackX, double fallbackZ) {
        double cx = (cfgCenterX == 0.0 && cfgCenterZ == 0.0) ? fallbackX : cfgCenterX;
        double cz = (cfgCenterX == 0.0 && cfgCenterZ == 0.0) ? fallbackZ : cfgCenterZ;
        startZone(level, cx, cz, cfgStartRadius, cfgTotalStages, cfgWaitSeconds, cfgShrinkSeconds, cfgBaseDamage);
    }

    public static void startZone(ServerLevel level, double cx, double cz, float startR,
                                 int stages, int waitSec, int shrinkSec, float baseDmg) {
        updateConfig(cx, cz, startR, stages, waitSec, shrinkSec, baseDmg);

        active = true;
        activeLevel = level;
        centerX = cx;
        centerZ = cz;
        currentRadius = cfgStartRadius;
        totalStages = cfgTotalStages;
        waitTicks = cfgWaitSeconds * 20;
        shrinkTicks = cfgShrinkSeconds * 20;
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
        // Последняя стадия закрывает круг полностью до 0, предыдущие — равномерно уменьшают радиус
        if (stage >= totalStages) {
            stageTargetRadius = 0.0F;
        } else {
            float fractionLeft = (float) (totalStages - stage) / (float) totalStages;
            stageTargetRadius = Math.max(12.0F, cfgStartRadius * fractionLeft);
        }
        stageMaxTicks = waitTicks;
        stageTimerTicks = waitTicks;
    }

    public static void stopZone(ServerLevel level) {
        active = false;
        activeLevel = null;
        if (level != null) {
            broadcastZone(level);
        }
    }

    public static int getDamageMultiplier() {
        return 1 << Math.max(0, currentStage - 1); // 1, 2, 4, 8, 16, 32
    }

    public static float getCurrentDamage() {
        return baseDamage * getDamageMultiplier();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !active || activeLevel == null) return;

        // 1. Логика таймера стадий и плавного сужения радиуса
        if (stageTimerTicks > 0) {
            stageTimerTicks--;
        }

        if (!shrinking) {
            if (stageTimerTicks <= 0) {
                shrinking = true;
                stageMaxTicks = shrinkTicks;
                stageTimerTicks = shrinkTicks;
                for (ServerPlayer sp : activeLevel.players()) {
                    sp.playNotifySound(ModSounds.RED_BEEP.get(), SoundSource.AMBIENT, 0.9F, 0.75F);
                    sp.displayClientMessage(Component.literal(
                            String.format("§c[ГАЗ НАСТУПАЕТ!] §fСтадия %d/%d — урон §e×%d (%.1f HP/с)!",
                                    currentStage, totalStages, getDamageMultiplier(), getCurrentDamage())), true);
                }
            }
        } else {
            float progress = 1.0F - (stageTimerTicks / (float) Math.max(1, stageMaxTicks));
            currentRadius = Mth.lerp(Mth.clamp(progress, 0.0F, 1.0F), stageStartRadius, stageTargetRadius);

            if (stageTimerTicks <= 0) {
                currentRadius = stageTargetRadius;
                if (currentStage < totalStages) {
                    beginStage(currentStage + 1);
                    for (ServerPlayer sp : activeLevel.players()) {
                        sp.displayClientMessage(Component.literal(
                                String.format("§e[СТАДИЯ %d/%d] §fУрон газа удвоен: §c×%d (%.1f HP/с)!",
                                        currentStage, totalStages, getDamageMultiplier(), getCurrentDamage())), true);
                    }
                } else {
                    // Финальная стадия завершена: держим радиус 0 с максимальным уроном
                    shrinking = false;
                    stageTimerTicks = 0;
                }
            }
        }

        // 2. Проверка каждого игрока: внутри газа -> расходуем фильтр противогаза или наносим урон!
        for (ServerPlayer sp : activeLevel.players()) {
            if (sp.isCreative() || sp.isSpectator() || sp.getVehicle() instanceof DropPlaneEntity) continue;

            double dist = Math.hypot(sp.getX() - centerX, sp.getZ() - centerZ);
            if (dist > currentRadius) {
                // Спавним зелёные частицы газа рядом с игроком
                if (sp.tickCount % 5 == 0) {
                    activeLevel.sendParticles(GasMissileEntity.TOXIC_GREEN,
                            sp.getX(), sp.getY() + 1.0, sp.getZ(), 2, 1.4, 0.9, 1.4, 0.01);
                }

                ItemStack mask = findWorkingGasMask(sp);
                if (!mask.isEmpty()) {
                    int left = GasMaskItem.getFilterTicks(mask) - 1;
                    GasMaskItem.setFilterTicks(mask, left);

                    if (left == 300) {
                        sp.displayClientMessage(Component.literal("§e[ПРОТИВОГАЗ] §fОсталось 15 секунд фильтра!"), true);
                    } else if (left == 0) {
                        activeLevel.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                                ModSounds.FILTER_BREAK.get(), SoundSource.PLAYERS, 1.0F, 0.9F);
                        sp.displayClientMessage(Component.literal("§c[ФИЛЬТР СЛОМАН!] §fЗамените фильтр противогаза (ПКМ фильтром)!"), true);
                    }
                } else {
                    // Без рабочего фильтра: урон каждую секунду (удваивается на каждой стадии!)
                    if (sp.tickCount % 20 == 0) {
                        float dmg = getCurrentDamage();
                        sp.hurt(activeLevel.damageSources().magic(), dmg);
                        activeLevel.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                                ModSounds.GAS_HISS.get(), SoundSource.PLAYERS, 0.65F, 0.85F);
                    }
                }
            }
        }

        // 3. Синхронизация состояния зоны со всеми клиентами каждые 5 тиков
        syncCounter++;
        if (syncCounter >= 5) {
            syncCounter = 0;
            broadcastZone(activeLevel);
        }
    }

    public static ItemStack findWorkingGasMask(ServerPlayer player) {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (GasMaskItem.hasWorkingFilter(head)) return head;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack inv = player.getInventory().getItem(i);
            if (GasMaskItem.hasWorkingFilter(inv)) return inv;
        }
        return ItemStack.EMPTY;
    }

    private static void broadcastZone(ServerLevel level) {
        SyncGasZoneS2CPacket pkt = new SyncGasZoneS2CPacket(
                active, centerX, centerZ, currentRadius, stageTargetRadius,
                currentStage, totalStages, shrinking, stageTimerTicks, baseDamage
        );
        for (ServerPlayer sp : level.players()) {
            ModMessages.sendToPlayer(pkt, sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ModMessages.sendToPlayer(new SyncGasZoneS2CPacket(
                    active, centerX, centerZ, currentRadius, stageTargetRadius,
                    currentStage, totalStages, shrinking, stageTimerTicks, baseDamage
            ), sp);
        }
    }
}
