package com.warzone.drop.data;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.item.GasMaskItem;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.SyncDownedStateS2CPacket;
import com.warzone.drop.network.SyncPlayerWarzoneHudS2CPacket;
import com.warzone.drop.network.SyncUavContactsS2CPacket;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Боевые механики Warzone (v2.1.0):
 * - Переработанная система НОКАУТА (Downed) и САМОРЕАНИМАЦИИ:
 *   Когда снесено всё здоровье, игрок падает (сидя-ползком, низкий хитбокс 0.78),
 *   может отползти за укрытие и удерживать кнопку [R] (или ПКМ шприцом) 4 секунды,
 *   чтобы применить Шприц самореанимации и встать с 12 HP!
 * - Бронепластины (3 синих слота = 150 очков), БПЛА-радар, Станция покупок.
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class WarzonePlayerData {
    public static final int MAX_ARMOR_POINTS = 150;
    public static final int MAX_BLEEDOUT_TICKS = 900;     // 45 секунд кровотечения
    public static final int SELF_REVIVE_NEEDED_TICKS = 80; // 4.0 секунды удержания кнопки [R]

    private static final String ARMOR_KEY = "wz_armor_points";
    public static final String DOWNED_KEY = "wz_is_downed";

    private static class DownedState {
        int bleedoutTicks = MAX_BLEEDOUT_TICKS;
        int graceTicks = 30; // 1.5 сек защиты сразу после падения
        boolean reviving = false;
        int reviveTicks = 0;
    }

    private static final Map<UUID, Integer> UAV_TICKS = new HashMap<>();
    private static final Map<UUID, DownedState> DOWNED_PLAYERS = new HashMap<>();

    public static boolean isDowned(Player player) {
        return player.getPersistentData().getBoolean(DOWNED_KEY);
    }

    public static int getArmorPoints(Player player) {
        return Mth.clamp(player.getPersistentData().getInt(ARMOR_KEY), 0, MAX_ARMOR_POINTS);
    }

    public static void setArmorPoints(ServerPlayer player, int points) {
        player.getPersistentData().putInt(ARMOR_KEY, Mth.clamp(points, 0, MAX_ARMOR_POINTS));
        syncHud(player);
    }

    public static boolean insertArmorPlate(ServerPlayer player) {
        int cur = getArmorPoints(player);
        if (cur >= MAX_ARMOR_POINTS) return false;
        int nextSlotTop = ((cur / 50) + 1) * 50;
        setArmorPoints(player, Math.min(MAX_ARMOR_POINTS, Math.max(cur + 50, nextSlotTop)));
        return true;
    }

    public static void activateUav(ServerPlayer player, int ticks) {
        UAV_TICKS.put(player.getUUID(), ticks);
        syncHud(player);
    }

    public static int getUavTicks(Player player) {
        return UAV_TICKS.getOrDefault(player.getUUID(), 0);
    }

    public static boolean hasSelfReviveSyringe(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ModItems.SELF_REVIVE.get())) return true;
        }
        return false;
    }

    public static void enterDownedState(ServerPlayer player) {
        UUID uuid = player.getUUID();
        DownedState st = new DownedState();
        DOWNED_PLAYERS.put(uuid, st);
        player.getPersistentData().putBoolean(DOWNED_KEY, true);
        player.setHealth(2.0F);
        player.setSprinting(false);
        player.refreshDimensions();

        ModMessages.sendToTrackingAndSelf(new SyncDownedStateS2CPacket(
                player.getId(), true, st.bleedoutTicks, 0, false), player);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.RED_BEEP.get(), SoundSource.PLAYERS, 1.0F, 0.55F);

        if (hasSelfReviveSyringe(player)) {
            player.displayClientMessage(Component.literal("§c[НОКАУТ!] §fОтползите в укрытие и удерживайте §a[R]§f для самореанимации!"), true);
        } else {
            player.displayClientMessage(Component.literal("§c[НОКАУТ!] §7У вас нет шприца самореанимации — кровотечение 45с!"), true);
        }
    }

    public static void setSelfReviving(ServerPlayer player, boolean active) {
        DownedState st = DOWNED_PLAYERS.get(player.getUUID());
        if (st == null) return;
        if (active && !hasSelfReviveSyringe(player)) {
            st.reviving = false;
            st.reviveTicks = 0;
            player.displayClientMessage(Component.literal("§c[НЕТ ШПРИЦА] §fВ инвентаре нет Набора самореанимации!"), true);
            return;
        }
        st.reviving = active;
        if (!active) st.reviveTicks = 0;
        ModMessages.sendToTrackingAndSelf(new SyncDownedStateS2CPacket(
                player.getId(), true, st.bleedoutTicks, st.reviveTicks, st.reviving), player);
    }

    private static void completeSelfRevive(ServerPlayer player) {
        if (!consumeItem(player, ModItems.SELF_REVIVE.get(), 1)) return;
        DOWNED_PLAYERS.remove(player.getUUID());
        player.getPersistentData().putBoolean(DOWNED_KEY, false);
        player.setHealth(12.0F);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 1));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1));
        player.refreshDimensions();

        ModMessages.sendToTrackingAndSelf(new SyncDownedStateS2CPacket(
                player.getId(), false, 0, 0, false), player);

        ServerLevel sl = player.serverLevel();
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 28, 0.4, 0.6, 0.4, 0.18);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.SELF_REVIVE_USE.get(), SoundSource.PLAYERS, 1.0F, 1.05F);
        player.displayClientMessage(Component.literal("§a[САМОРЕАНИМАЦИЯ ЗАВЕРШЕНА] §fВы снова в строю!"), true);
    }

    private static void clearDowned(ServerPlayer player) {
        DOWNED_PLAYERS.remove(player.getUUID());
        player.getPersistentData().putBoolean(DOWNED_KEY, false);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.refreshDimensions();
        ModMessages.sendToTrackingAndSelf(new SyncDownedStateS2CPacket(player.getId(), false, 0, 0, false), player);
    }

    public static void syncHud(ServerPlayer player) {
        ModMessages.sendToPlayer(new SyncPlayerWarzoneHudS2CPacket(getArmorPoints(player), getUavTicks(player)), player);
    }

    public static void handleBuyStationPurchase(ServerPlayer player, int itemId) {
        int cashCost, emeraldCost;
        ItemStack reward;
        String title;

        switch (itemId) {
            case 0 -> { cashCost = 2; emeraldCost = 1; reward = new ItemStack(ModItems.GAS_FILTER.get(), 1); title = "Сменный фильтр (2:00)"; }
            case 1 -> { cashCost = 3; emeraldCost = 2; reward = new ItemStack(ModItems.ARMOR_PLATE.get(), 3); title = "Бронепластины x3"; }
            case 2 -> { cashCost = 4; emeraldCost = 3; reward = GasMaskItem.createFreshMask(); title = "Тактический противогаз"; }
            case 3 -> { cashCost = 5; emeraldCost = 4; reward = new ItemStack(ModItems.UAV_TABLET.get(), 1); title = "БПЛА-разведчик"; }
            case 4 -> { cashCost = 6; emeraldCost = 5; reward = new ItemStack(ModItems.SELF_REVIVE.get(), 1); title = "Шприц самореанимации"; }
            case 5 -> { cashCost = 8; emeraldCost = 6; reward = new ItemStack(ModItems.LOADOUT_MARKER.get(), 1); title = "Ящик снабжения"; }
            default -> { return; }
        }

        boolean paid = player.getAbilities().instabuild;
        if (!paid && consumeItem(player, ModItems.WARZONE_CASH.get(), cashCost)) paid = true;
        else if (!paid && consumeItem(player, Items.EMERALD, emeraldCost)) paid = true;

        if (!paid) {
            player.displayClientMessage(Component.literal(
                    String.format("§c[СТАНЦИЯ ПОКУПОК] §fНужно $%d (жетонов: %d) или %d изумр.",
                            cashCost * 100, cashCost, emeraldCost)), true);
            return;
        }

        if (!player.getInventory().add(reward)) player.drop(reward, false);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.BUY_CONFIRM.get(), SoundSource.PLAYERS, 1.0F, 1.25F);
        player.displayClientMessage(Component.literal("§a[КУПЛЕНО] §f" + title), true);
    }

    private static boolean consumeItem(ServerPlayer player, net.minecraft.world.item.Item item, int count) {
        int have = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) have += s.getCount();
        }
        if (have < count) return false;
        int left = count;
        for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) {
                int take = Math.min(left, s.getCount());
                s.shrink(take);
                left -= take;
            }
        }
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer sp)) return;

        // 1. Обработка состояния НОКАУТА и самореанимации
        DownedState st = DOWNED_PLAYERS.get(sp.getUUID());
        if (st != null) {
            if (sp.isDeadOrDying() || sp.isCreative() || sp.isSpectator()) {
                clearDowned(sp);
            } else {
                sp.setSprinting(false);
                if (st.graceTicks > 0) st.graceTicks--;

                // Медленное отползание (или полная остановка во время укола шприцом)
                int slowAmp = st.reviving ? 6 : 3;
                if (sp.tickCount % 10 == 0) {
                    sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, slowAmp, false, false, false));
                }

                if (st.reviving) {
                    if (!hasSelfReviveSyringe(sp)) {
                        st.reviving = false;
                        st.reviveTicks = 0;
                    } else {
                        st.reviveTicks++;
                        if (st.reviveTicks % 20 == 0) {
                            sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                                    ModSounds.PLATE_INSERT.get(), SoundSource.PLAYERS, 0.55F, 1.55F);
                        }
                        if (st.reviveTicks >= SELF_REVIVE_NEEDED_TICKS) {
                            completeSelfRevive(sp);
                            return;
                        }
                    }
                } else {
                    st.bleedoutTicks--;
                    if (st.bleedoutTicks <= 0) {
                        // Время кровотечения вышло — настоящая смерть
                        GasZoneManager.tryAutoUnequipGasMask(sp, true);
                        clearDowned(sp);
                        sp.hurt(sp.damageSources().genericKill(), 1000.0F);
                        return;
                    }
                }

                if (sp.tickCount % 5 == 0) {
                    ModMessages.sendToTrackingAndSelf(new SyncDownedStateS2CPacket(
                            sp.getId(), true, st.bleedoutTicks, st.reviveTicks, st.reviving), sp);
                }
            }
        }

        // 2. БПЛА-радар
        int uav = getUavTicks(sp);
        if (uav > 0) {
            int next = uav - 1;
            if (next <= 0) {
                UAV_TICKS.remove(sp.getUUID());
                syncHud(sp);
                sp.displayClientMessage(Component.literal("§7[БПЛА] Возвращение на базу."), true);
            } else {
                UAV_TICKS.put(sp.getUUID(), next);
                if (next % 10 == 0) {
                    sendUavContacts(sp);
                    syncHud(sp);
                }
            }
        }
    }

    private static void sendUavContacts(ServerPlayer sp) {
        ServerLevel sl = sp.serverLevel();
        List<Float> relX = new ArrayList<>();
        List<Float> relZ = new ArrayList<>();
        List<Boolean> isPlayerList = new ArrayList<>();
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(110.0))) {
            if (e == sp || !e.isAlive() || e.isSpectator()) continue;
            if (e instanceof Player || e instanceof Enemy) {
                relX.add((float) (e.getX() - sp.getX()));
                relZ.add((float) (e.getZ() - sp.getZ()));
                isPlayerList.add(e instanceof Player);
                if (relX.size() >= 32) break;
            }
        }
        ModMessages.sendToPlayer(new SyncUavContactsS2CPacket(relX, relZ, isPlayerList), sp);
    }

    @SubscribeEvent
    public static void onEntitySize(EntityEvent.Size event) {
        if (event.getEntity() instanceof Player p && isDowned(p)) {
            // Сидяче-ползучее положение — низкий хитбокс (можно заползать за укрытия!)
            event.setNewSize(EntityDimensions.scalable(0.6F, 0.78F));
            event.setNewEyeHeight(0.54F);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (isDowned(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;

        // Защита на 1.5 сек сразу после падения в нокаут, чтобы не добило тем же ударом
        DownedState st = DOWNED_PLAYERS.get(sp.getUUID());
        if (st != null) {
            if (st.graceTicks > 0 && !event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
                event.setCanceled(true);
                return;
            }
            // Если игрок в нокауте получает урон от газа/врага — он ускоряет кровотечение
            if (event.getSource().is(DamageTypes.MAGIC)) {
                st.bleedoutTicks = Math.max(0, st.bleedoutTicks - Math.round(event.getAmount() * 25.0F));
                event.setCanceled(true);
                return;
            }
            return;
        }

        if (event.getSource().is(DamageTypes.MAGIC)
                || event.getSource().is(DamageTypes.FALL)
                || event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return;
        }

        int armorPts = getArmorPoints(sp);
        if (armorPts <= 0) return;

        float absorbCapacityHp = armorPts / 15.0F;
        float dmg = event.getAmount();
        if (absorbCapacityHp >= dmg) {
            setArmorPoints(sp, armorPts - Math.max(1, Math.round(dmg * 15.0F)));
            event.setAmount(0.0F);
            event.setCanceled(true);
            sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    ModSounds.PLATE_INSERT.get(), SoundSource.PLAYERS, 0.7F, 1.8F);
        } else {
            setArmorPoints(sp, 0);
            event.setAmount(dmg - absorbCapacityHp);
            sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    ModSounds.FILTER_BREAK.get(), SoundSource.PLAYERS, 0.9F, 1.4F);
            sp.displayClientMessage(Component.literal("§c[БРОНЯ ПРОБИТА!]"), true);
        }
    }

    // При сносе всего здоровья игрок падает в НОКАУТ (а не умирает сразу!)
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD) || event.getSource().is(DamageTypes.GENERIC_KILL)) {
            GasZoneManager.tryAutoUnequipGasMask(sp, true);
            clearDowned(sp);
            return;
        }

        if (!isDowned(sp)) {
            event.setCanceled(true);
            enterDownedState(sp);
        } else {
            // Добивание в нокауте -> настоящая смерть (безопасно возвращаем шлем!)
            GasZoneManager.tryAutoUnequipGasMask(sp, true);
            clearDowned(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            clearDowned(sp);
            syncHud(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getEntity().getPersistentData().putInt(ARMOR_KEY, 0);
        event.getEntity().getPersistentData().putBoolean(DOWNED_KEY, false);
        DOWNED_PLAYERS.remove(event.getEntity().getUUID());
        UAV_TICKS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DOWNED_PLAYERS.remove(event.getEntity().getUUID());
        UAV_TICKS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer tracked && event.getEntity() instanceof ServerPlayer viewer) {
            DownedState st = DOWNED_PLAYERS.get(tracked.getUUID());
            if (st != null) {
                ModMessages.sendToPlayer(new SyncDownedStateS2CPacket(
                        tracked.getId(), true, st.bleedoutTicks, st.reviveTicks, st.reviving), viewer);
            }
        }
    }
}
