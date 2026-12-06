package com.warzone.drop.data;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.item.GasMaskItem;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.network.ModMessages;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Серверная логика боевых механик Warzone:
 * - Бронепластины (3 синих слота = 150 очков = 10 HP поглощения урона).
 * - БПЛА-разведчик (25 секунд подсветки врагов/игроков на мини-радаре).
 * - Самореанимация (пассивно спасает от смерти 1 раз).
 * - Покупки на Станции покупок (за боевые жетоны или изумруды).
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class WarzonePlayerData {
    public static final int MAX_ARMOR_POINTS = 150; // 3 пластины по 50 очков
    private static final String ARMOR_KEY = "wz_armor_points";

    private static final Map<UUID, Integer> UAV_TICKS = new HashMap<>();

    public static int getArmorPoints(Player player) {
        return Mth.clamp(player.getPersistentData().getInt(ARMOR_KEY), 0, MAX_ARMOR_POINTS);
    }

    public static void setArmorPoints(ServerPlayer player, int points) {
        int clamped = Mth.clamp(points, 0, MAX_ARMOR_POINTS);
        player.getPersistentData().putInt(ARMOR_KEY, clamped);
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

    public static void syncHud(ServerPlayer player) {
        ModMessages.sendToPlayer(new SyncPlayerWarzoneHudS2CPacket(
                getArmorPoints(player),
                getUavTicks(player)
        ), player);
    }

    // Покупка на Станции покупок (id: 0=Фильтр, 1=Пластины x3, 2=Противогаз, 3=БПЛА, 4=Самореанимация, 5=Ящик снабжения)
    public static void handleBuyStationPurchase(ServerPlayer player, int itemId) {
        int cashCost;
        int emeraldCost;
        ItemStack reward;
        String title;

        switch (itemId) {
            case 0 -> { cashCost = 2; emeraldCost = 1; reward = new ItemStack(ModItems.GAS_FILTER.get(), 1); title = "Сменный фильтр (2:00)"; }
            case 1 -> { cashCost = 3; emeraldCost = 2; reward = new ItemStack(ModItems.ARMOR_PLATE.get(), 3); title = "Бронепластины x3"; }
            case 2 -> { cashCost = 4; emeraldCost = 3; reward = GasMaskItem.createFreshMask(); title = "Тактический противогаз"; }
            case 3 -> { cashCost = 5; emeraldCost = 4; reward = new ItemStack(ModItems.UAV_TABLET.get(), 1); title = "БПЛА-разведчик"; }
            case 4 -> { cashCost = 6; emeraldCost = 5; reward = new ItemStack(ModItems.SELF_REVIVE.get(), 1); title = "Самореанимация"; }
            case 5 -> { cashCost = 8; emeraldCost = 6; reward = new ItemStack(ModItems.LOADOUT_MARKER.get(), 1); title = "Ящик снабжения"; }
            default -> { return; }
        }

        boolean paid = player.getAbilities().instabuild;
        if (!paid && consumeItem(player, ModItems.WARZONE_CASH.get(), cashCost)) {
            paid = true;
        } else if (!paid && consumeItem(player, Items.EMERALD, emeraldCost)) {
            paid = true;
        }

        if (!paid) {
            player.displayClientMessage(Component.literal(
                    String.format("§c[СТАНЦИЯ ПОКУПОК] §fНедостаточно средств! Нужно $%d (жетонов: %d) или %d изумр.",
                            cashCost * 100, cashCost, emeraldCost)), true);
            return;
        }

        if (!player.getInventory().add(reward)) {
            player.drop(reward, false);
        }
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

        int uav = getUavTicks(sp);
        if (uav > 0) {
            int next = uav - 1;
            if (next <= 0) {
                UAV_TICKS.remove(sp.getUUID());
                syncHud(sp);
                sp.displayClientMessage(Component.literal("§7[БПЛА] Запас топлива исчерпан — возвращение на базу."), true);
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

    // Бронепластины поглощают боевой урон (кроме газа/магии, падения и пустоты)
    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (event.getSource().is(DamageTypes.MAGIC)
                || event.getSource().is(DamageTypes.FALL)
                || event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return;
        }

        int armorPts = getArmorPoints(sp);
        if (armorPts <= 0) return;

        // 15 очков брони = 1.0 HP поглощённого урона (150 очков = 10 HP щита)
        float absorbCapacityHp = armorPts / 15.0F;
        float dmg = event.getAmount();

        if (absorbCapacityHp >= dmg) {
            int spent = Math.max(1, Math.round(dmg * 15.0F));
            setArmorPoints(sp, armorPts - spent);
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

    // Пассивная Самореанимация (Self-Revive Kit)
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) return;

        if (consumeItem(sp, ModItems.SELF_REVIVE.get(), 1)) {
            event.setCanceled(true);
            sp.setHealth(8.0F);
            sp.removeAllEffects();
            sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 2));

            ServerLevel sl = sp.serverLevel();
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1.0, sp.getZ(), 32, 0.4, 0.6, 0.4, 0.2);
            sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    ModSounds.SELF_REVIVE_USE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            sp.displayClientMessage(Component.literal("§a[САМОРЕАНИМАЦИЯ] §fВы вернулись в строй!"), true);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            syncHud(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getEntity().getPersistentData().putInt(ARMOR_KEY, 0);
        UAV_TICKS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UAV_TICKS.remove(event.getEntity().getUUID());
    }
}
