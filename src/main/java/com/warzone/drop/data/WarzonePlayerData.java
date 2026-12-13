package com.warzone.drop.data;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.item.GasMaskItem;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.SyncDownedStateS2CPacket;
import com.warzone.drop.network.SyncPlayerWarzoneHudS2CPacket;
import com.warzone.drop.network.SyncReviveProgressS2CPacket;
import com.warzone.drop.network.SyncUavContactsS2CPacket;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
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
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Боевые механики Warzone (v3.7.0):
 * - В нокауте основное оружие и предметы временно убираются в бэкап, а игроку выдаётся
 *   пистолет последнего шанса (стрелять можно ТОЛЬКО им!). При смерти, поднятии союзником,
 *   самореанимации или выходе весь инвентарь гарантированно возвращается без потерь и дюпа!
 * - Лимит покупок на Станции покупок: 3 шприца самореанимации на игрока за раунд и 2 возрождения союзников на команду!
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class WarzonePlayerData {
    public static final int MAX_ARMOR_POINTS = 150;
    public static final int MAX_BLEEDOUT_TICKS = 900;
    public static final int SELF_REVIVE_NEEDED_TICKS = 80; // 4.0 сек
    public static final int ALLY_REVIVE_NEEDED_TICKS = 80; // 4.0 сек
    public static final int MAX_SELF_REVIVES_PER_ROUND = 3;

    private static final String ARMOR_KEY = "wz_armor_points";
    public static final String DOWNED_KEY = "wz_is_downed";
    private static final String DOWNED_INV_BACKUP_KEY = "wz_downed_inv_backup";
    private static final String DOWNED_SEL_BACKUP_KEY = "wz_downed_sel_backup";

    private static class DownedState {
        int bleedoutTicks = MAX_BLEEDOUT_TICKS;
        int graceTicks = 30;
        boolean selfReviving = false;
        int selfReviveTicks = 0;
        UUID allyReviverId = null;
        int allyReviveTicks = 0;
        UUID knockedBy = null;
        boolean hadSyringe = false;
        ListTag savedMainInv = null;
        int savedSelected = 0;
    }

    private static final Map<UUID, Integer> UAV_TICKS = new HashMap<>();
    private static final Map<UUID, DownedState> DOWNED_PLAYERS = new HashMap<>();
    private static final Map<UUID, UUID> ACTIVE_ALLY_REVIVES = new HashMap<>();
    private static final Map<UUID, Integer> SELF_REVIVES_BOUGHT = new HashMap<>();

    public static void resetMatchQuotas() {
        SELF_REVIVES_BOUGHT.clear();
    }

    public static int getRemainingSelfRevives(ServerPlayer player) {
        if (player == null) return MAX_SELF_REVIVES_PER_ROUND;
        int bought = SELF_REVIVES_BOUGHT.getOrDefault(player.getUUID(), 0);
        return Math.max(0, MAX_SELF_REVIVES_PER_ROUND - bought);
    }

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
        DownedState st = DOWNED_PLAYERS.get(player.getUUID());
        if (st != null && st.savedMainInv != null) {
            return st.hadSyringe;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ModItems.SELF_REVIVE.get())) return true;
        }
        return false;
    }

    /**
     * Сохраняет все предметы (кроме слотов брони!) и выдаёт нокнутому игроку только пистолет!
     */
    private static void swapToDownedPistol(ServerPlayer player, DownedState st) {
        ListTag backup = new ListTag();
        boolean foundSyringe = false;

        // Сохраняем 36 основных слотов (0..35) и левую руку (offhand = 40), НЕ трогая броню и противогаз на голове!
        for (int slot = 0; slot < 36; slot++) {
            ItemStack item = player.getInventory().items.get(slot);
            if (!item.isEmpty()) {
                if (item.is(ModItems.SELF_REVIVE.get())) foundSyringe = true;
                CompoundTag entry = new CompoundTag();
                entry.putByte("Slot", (byte) slot);
                item.save(entry);
                backup.add(entry);
                player.getInventory().items.set(slot, ItemStack.EMPTY);
            }
        }
        ItemStack offhand = player.getInventory().offhand.get(0);
        if (!offhand.isEmpty()) {
            if (offhand.is(ModItems.SELF_REVIVE.get())) foundSyringe = true;
            CompoundTag entry = new CompoundTag();
            entry.putByte("Slot", (byte) 40);
            offhand.save(entry);
            backup.add(entry);
            player.getInventory().offhand.set(0, ItemStack.EMPTY);
        }

        st.hadSyringe = foundSyringe;
        st.savedMainInv = backup;
        st.savedSelected = player.getInventory().selected;

        // Дублируем в PersistentData для 100% сохранности при краше/перезаходе!
        player.getPersistentData().put(DOWNED_INV_BACKUP_KEY, backup.copy());
        player.getPersistentData().putInt(DOWNED_SEL_BACKUP_KEY, st.savedSelected);

        GulagWeaponProvider.equipDownedPistol(player);
    }

    private static void restoreDownedInventory(ServerPlayer player, DownedState st) {
        ListTag backup = (st != null && st.savedMainInv != null)
                ? st.savedMainInv
                : (player.getPersistentData().contains(DOWNED_INV_BACKUP_KEY, Tag.TAG_LIST)
                        ? player.getPersistentData().getList(DOWNED_INV_BACKUP_KEY, Tag.TAG_COMPOUND)
                        : null);
        if (backup == null) return;

        int sel = (st != null && st.savedMainInv != null)
                ? st.savedSelected
                : player.getPersistentData().getInt(DOWNED_SEL_BACKUP_KEY);

        // Очищаем временный пистолет и патроны нокаута (не трогая надетую броню!)
        for (int slot = 0; slot < 36; slot++) {
            player.getInventory().items.set(slot, ItemStack.EMPTY);
        }
        player.getInventory().offhand.set(0, ItemStack.EMPTY);

        // Возвращаем ровно весь исходный инвентарь и основное оружие!
        for (int i = 0; i < backup.size(); i++) {
            CompoundTag entry = backup.getCompound(i);
            int slot = entry.getByte("Slot") & 0xFF;
            ItemStack restored = ItemStack.of(entry);
            if (slot < 36) {
                player.getInventory().items.set(slot, restored);
            } else if (slot == 40) {
                player.getInventory().offhand.set(0, restored);
            }
        }
        player.getInventory().selected = Mth.clamp(sel, 0, 8);
        if (st != null) st.savedMainInv = null;
        player.getPersistentData().remove(DOWNED_INV_BACKUP_KEY);
        player.getPersistentData().remove(DOWNED_SEL_BACKUP_KEY);
        player.inventoryMenu.broadcastChanges();
    }

    public static void enterDownedState(ServerPlayer player, UUID knockedBy) {
        UUID uuid = player.getUUID();
        DownedState st = new DownedState();
        st.knockedBy = knockedBy;
        DOWNED_PLAYERS.put(uuid, st);
        if (knockedBy != null) {
            ServerPlayer attacker = player.serverLevel().getServer().getPlayerList().getPlayer(knockedBy);
            if (attacker != null) {
                attacker.displayClientMessage(Component.literal("§e[НОКНУТ] §fВы нокнули §c" + player.getGameProfile().getName() + "§f!"), true);
            }
        }
        player.getPersistentData().putBoolean(DOWNED_KEY, true);
        player.setHealth(2.0F);
        player.setSprinting(false);
        swapToDownedPistol(player, st);
        player.refreshDimensions();

        ModMessages.sendToTrackingAndSelf(new SyncDownedStateS2CPacket(
                player.getId(), true, st.bleedoutTicks, 0, false, false), player);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.RED_BEEP.get(), SoundSource.PLAYERS, 1.0F, 0.55F);

        if (st.hadSyringe) {
            player.displayClientMessage(Component.literal("§c[НОКАУТ!] §fОтстреливайтесь пистолетом или держите §a[R] §f(шприц) / ждите §a[F]§f!"), true);
        } else {
            player.displayClientMessage(Component.literal("§c[НОКАУТ!] §fУ вас пистолет последнего шанса! Союзник может поднять вас на §a[F]§f!"), true);
        }
    }

    public static void setSelfReviving(ServerPlayer player, boolean active) {
        DownedState st = DOWNED_PLAYERS.get(player.getUUID());
        if (st == null) return;
        if (active && !hasSelfReviveSyringe(player)) {
            st.selfReviving = false;
            st.selfReviveTicks = 0;
            player.displayClientMessage(Component.literal("§c[НЕТ ШПРИЦА] §fВ инвентаре нет Шприца самореанимации!"), true);
            return;
        }
        st.selfReviving = active;
        if (!active) st.selfReviveTicks = 0;
        syncDowned(player, st);
    }

    public static void setAllyReviving(ServerPlayer reviver, boolean active) {
        UUID revId = reviver.getUUID();
        if (!active || isDowned(reviver) || !reviver.isAlive()) {
            cancelAllyRevive(reviver);
            return;
        }

        ServerPlayer nearest = null;
        double bestDistSq = 3.6 * 3.6;
        for (ServerPlayer candidate : reviver.serverLevel().players()) {
            if (!isDowned(candidate) || !candidate.isAlive()) continue;
            if (!TeamManager.canReviveEachOther(reviver, candidate)) continue;
            double dSq = candidate.distanceToSqr(reviver);
            if (dSq <= bestDistSq) {
                bestDistSq = dSq;
                nearest = candidate;
            }
        }

        if (nearest == null) {
            cancelAllyRevive(reviver);
            return;
        }

        DownedState st = DOWNED_PLAYERS.get(nearest.getUUID());
        if (st == null) return;

        ACTIVE_ALLY_REVIVES.put(revId, nearest.getUUID());
        st.allyReviverId = revId;
        ModMessages.sendToPlayer(new SyncReviveProgressS2CPacket(
                true, nearest.getDisplayName().getString(), st.allyReviveTicks), reviver);
        syncDowned(nearest, st);
    }

    private static void cancelAllyRevive(ServerPlayer reviver) {
        UUID targetId = ACTIVE_ALLY_REVIVES.remove(reviver.getUUID());
        if (targetId != null) {
            DownedState st = DOWNED_PLAYERS.get(targetId);
            if (st != null && reviver.getUUID().equals(st.allyReviverId)) {
                st.allyReviverId = null;
                st.allyReviveTicks = 0;
                ServerPlayer target = reviver.serverLevel().getServer().getPlayerList().getPlayer(targetId);
                if (target != null) syncDowned(target, st);
            }
        }
        ModMessages.sendToPlayer(new SyncReviveProgressS2CPacket(false, "", 0), reviver);
    }

    private static void finishRevive(ServerPlayer player, boolean usedSyringe, String reviverName) {
        DownedState oldSt = DOWNED_PLAYERS.remove(player.getUUID());
        // Сначала возвращаем основное оружие и инвентарь, затем списываем 1 шприц (если была самореанимация)!
        restoreDownedInventory(player, oldSt);
        if (usedSyringe && !consumeItem(player, ModItems.SELF_REVIVE.get(), 1)) {
            // Защита на случай сбоя
            if (oldSt != null && !oldSt.hadSyringe) return;
        }

        if (oldSt != null && oldSt.allyReviverId != null) {
            ACTIVE_ALLY_REVIVES.remove(oldSt.allyReviverId);
            ServerPlayer rev = player.serverLevel().getServer().getPlayerList().getPlayer(oldSt.allyReviverId);
            if (rev != null) {
                ModMessages.sendToPlayer(new SyncReviveProgressS2CPacket(false, "", 0), rev);
                rev.displayClientMessage(Component.literal("§a[СОЮЗНИК ПОДНЯТ!] §fВы подняли " + player.getDisplayName().getString()), true);
            }
        }

        player.getPersistentData().putBoolean(DOWNED_KEY, false);
        player.setHealth(12.0F);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 1));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1));
        player.refreshDimensions();

        ModMessages.sendToTrackingAndSelf(new SyncDownedStateS2CPacket(
                player.getId(), false, 0, 0, false, false), player);

        ServerLevel sl = player.serverLevel();
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 26, 0.4, 0.6, 0.4, 0.16);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.SELF_REVIVE_USE.get(), SoundSource.PLAYERS, 1.0F, 1.05F);
        if (usedSyringe) {
            player.displayClientMessage(Component.literal("§a[САМОРЕАНИМАЦИЯ ЗАВЕРШЕНА] §fОсновное оружие возвращено!"), true);
        } else {
            player.displayClientMessage(Component.literal("§a[ВАС ПОДНЯЛИ!] §fСоюзник " + reviverName + " вернул вас в бой!"), true);
        }
    }

    public static void forceReviveForVictory(ServerPlayer player) {
        if (!isDowned(player)) return;
        finishRevive(player, false, "Эвакуация");
    }

    public static void clearDowned(ServerPlayer player) {
        DownedState st = DOWNED_PLAYERS.remove(player.getUUID());
        restoreDownedInventory(player, st);
        if (st != null && st.allyReviverId != null) {
            ACTIVE_ALLY_REVIVES.remove(st.allyReviverId);
            ServerPlayer rev = player.serverLevel().getServer().getPlayerList().getPlayer(st.allyReviverId);
            if (rev != null) ModMessages.sendToPlayer(new SyncReviveProgressS2CPacket(false, "", 0), rev);
        }
        player.getPersistentData().putBoolean(DOWNED_KEY, false);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.refreshDimensions();
        ModMessages.sendToTrackingAndSelf(new SyncDownedStateS2CPacket(
                player.getId(), false, 0, 0, false, false), player);
    }

    private static void syncDowned(ServerPlayer sp, DownedState st) {
        boolean allyBusy = st.allyReviverId != null;
        int prog = allyBusy ? st.allyReviveTicks : st.selfReviveTicks;
        ModMessages.sendToTrackingAndSelf(new SyncDownedStateS2CPacket(
                sp.getId(), true, st.bleedoutTicks, prog, st.selfReviving, allyBusy), sp);
    }

    public static void syncHud(ServerPlayer player) {
        ModMessages.sendToPlayer(new SyncPlayerWarzoneHudS2CPacket(
                getArmorPoints(player),
                getUavTicks(player),
                getRemainingSelfRevives(player),
                TeamManager.getRemainingTeamBuybacks(player)
        ), player);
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
            case 4 -> {
                if (getRemainingSelfRevives(player) <= 0) {
                    player.displayClientMessage(Component.literal(
                            "§c[ЛИМИТ ШПРИЦОВ] §fЗа раунд можно купить максимум " + MAX_SELF_REVIVES_PER_ROUND + " шприца самореанимации!"), true);
                    return;
                }
                cashCost = 6; emeraldCost = 5;
                reward = new ItemStack(ModItems.SELF_REVIVE.get(), 1);
                title = "3D Шприц самореанимации";
            }
            case 5 -> { cashCost = 8; emeraldCost = 6; reward = new ItemStack(ModItems.LOADOUT_MARKER.get(), 1); title = "Ящик снабжения"; }
            case 6 -> {
                if (TeamManager.getRemainingTeamBuybacks(player) <= 0) {
                    player.displayClientMessage(Component.literal(
                            "§c[ЛИМИТ ВОЗРОЖДЕНИЙ] §fКоманда исчерпала лимит возрождений союзников (" + TeamManager.MAX_TEAM_BUYBACKS + "/" + TeamManager.MAX_TEAM_BUYBACKS + ")!"), true);
                    return;
                }
                ServerPlayer deadMate = TeamManager.findEliminatedTeammate(player);
                if (deadMate == null) {
                    player.displayClientMessage(Component.literal("§7[СТАНЦИЯ ПОКУПОК] Все ваши союзники сейчас живы!"), true);
                    return;
                }
                boolean ok = player.getAbilities().instabuild
                        || consumeItem(player, ModItems.WARZONE_CASH.get(), 4)
                        || consumeItem(player, Items.EMERALD, 3);
                if (!ok) {
                    player.displayClientMessage(Component.literal("§c[СТАНЦИЯ ПОКУПОК] §fДля возрождения напарника нужно $400 (4 жетона) или 3 изумр."), true);
                    return;
                }
                if (TeamManager.buyBackTeammate(player, deadMate)) {
                    player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                            ModSounds.BUY_CONFIRM.get(), SoundSource.PLAYERS, 1.0F, 1.15F);
                }
                return;
            }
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

        if (itemId == 4) {
            SELF_REVIVES_BOUGHT.put(player.getUUID(), SELF_REVIVES_BOUGHT.getOrDefault(player.getUUID(), 0) + 1);
            syncHud(player);
        }

        if (!player.getInventory().add(reward)) player.drop(reward, false);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.BUY_CONFIRM.get(), SoundSource.PLAYERS, 1.0F, 1.25F);
        String suffix = (itemId == 4)
                ? (" §7(осталось за раунд: §e" + getRemainingSelfRevives(player) + "/" + MAX_SELF_REVIVES_PER_ROUND + "§7)")
                : "";
        player.displayClientMessage(Component.literal("§a[КУПЛЕНО] §f" + title + suffix), true);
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

        // 1. Обработка состояния НОКАУТА (пистолет в слоте 0, самореанимация или поднятие союзником)
        DownedState st = DOWNED_PLAYERS.get(sp.getUUID());
        if (st != null) {
            if (sp.isDeadOrDying() || sp.isCreative() || sp.isSpectator()) {
                clearDowned(sp);
            } else {
                sp.setSprinting(false);
                // Удерживаем выбранный слот на пистолете (слот 0), чтобы нельзя было взять ничего другого!
                if (sp.getInventory().selected != 0) {
                    sp.getInventory().selected = 0;
                }
                if (st.graceTicks > 0) st.graceTicks--;

                ServerPlayer allyReviver = null;
                if (st.allyReviverId != null) {
                    allyReviver = sp.serverLevel().getServer().getPlayerList().getPlayer(st.allyReviverId);
                    if (allyReviver == null || !allyReviver.isAlive() || isDowned(allyReviver)
                            || allyReviver.level() != sp.level() || allyReviver.distanceToSqr(sp) > 4.2 * 4.2) {
                        if (allyReviver != null) cancelAllyRevive(allyReviver);
                        else { st.allyReviverId = null; st.allyReviveTicks = 0; }
                        allyReviver = null;
                    }
                }

                boolean busy = st.selfReviving || allyReviver != null;
                int slowAmp = busy ? 6 : 3;
                if (sp.tickCount % 10 == 0) {
                    sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, slowAmp, false, false, false));
                }

                if (allyReviver != null) {
                    st.allyReviveTicks++;
                    if (st.allyReviveTicks % 20 == 0) {
                        sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                                ModSounds.PLATE_INSERT.get(), SoundSource.PLAYERS, 0.55F, 1.4F);
                    }
                    if (st.allyReviveTicks % 3 == 0) {
                        ModMessages.sendToPlayer(new SyncReviveProgressS2CPacket(
                                true, sp.getDisplayName().getString(), st.allyReviveTicks), allyReviver);
                    }
                    if (st.allyReviveTicks >= ALLY_REVIVE_NEEDED_TICKS) {
                        finishRevive(sp, false, allyReviver.getDisplayName().getString());
                        return;
                    }
                } else if (st.selfReviving) {
                    if (!hasSelfReviveSyringe(sp)) {
                        st.selfReviving = false;
                        st.selfReviveTicks = 0;
                    } else {
                        st.selfReviveTicks++;
                        if (st.selfReviveTicks % 20 == 0) {
                            sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                                    ModSounds.PLATE_INSERT.get(), SoundSource.PLAYERS, 0.55F, 1.55F);
                        }
                        if (st.selfReviveTicks >= SELF_REVIVE_NEEDED_TICKS) {
                            finishRevive(sp, true, "");
                            return;
                        }
                    }
                } else {
                    st.bleedoutTicks--;
                    if (st.bleedoutTicks <= 0) {
                        UUID killerId = st.knockedBy;
                        GasZoneManager.tryAutoUnequipGasMask(sp, true);
                        clearDowned(sp);
                        boolean sentToGulag = TeamManager.onPlayerFinalDeath(sp, killerId);
                        if (!sentToGulag) {
                            sp.getPersistentData().putBoolean("wz_death_processed", true);
                            sp.hurt(sp.damageSources().genericKill(), 1000.0F);
                        }
                        return;
                    }
                }

                if (sp.tickCount % 4 == 0) {
                    syncDowned(sp, st);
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
            if (e instanceof Player other && TeamManager.areTeammates(sp, other)) continue;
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
            event.setNewSize(EntityDimensions.scalable(0.6F, 0.62F));
            event.setNewEyeHeight(0.42F);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (isDowned(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onItemToss(ItemTossEvent event) {
        // Не даём выкинуть временный пистолет нокаута на землю!
        if (event.getPlayer() != null && isDowned(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (GulagManager.isInGulag(sp.getUUID())) return;
        if (TeamManager.isFriendlyDamage(sp, event.getSource())) {
            event.setCanceled(true);
            return;
        }

        DownedState st = DOWNED_PLAYERS.get(sp.getUUID());
        if (st != null) {
            if (st.graceTicks > 0 && !event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
                event.setCanceled(true);
                return;
            }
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

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (GulagManager.isInGulag(sp.getUUID())) return;

        if (sp.getPersistentData().getBoolean("wz_death_processed")) {
            sp.getPersistentData().remove("wz_death_processed");
            return;
        }

        Player directAttacker = TeamManager.getAttackerPlayer(event.getSource());
        UUID directKillerId = (directAttacker != null && !directAttacker.getUUID().equals(sp.getUUID())
                && !TeamManager.areTeammates(sp, directAttacker))
                ? directAttacker.getUUID() : null;

        if (event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD) || event.getSource().is(DamageTypes.GENERIC_KILL)) {
            DownedState st = DOWNED_PLAYERS.get(sp.getUUID());
            UUID killerId = (st != null && st.knockedBy != null) ? st.knockedBy : directKillerId;
            GasZoneManager.tryAutoUnequipGasMask(sp, true);
            clearDowned(sp);
            if (TeamManager.onPlayerFinalDeath(sp, killerId)) {
                event.setCanceled(true);
            }
            return;
        }

        if (!isDowned(sp)) {
            event.setCanceled(true);
            enterDownedState(sp, directKillerId);
        } else {
            DownedState st = DOWNED_PLAYERS.get(sp.getUUID());
            UUID killerId = (st != null && st.knockedBy != null) ? st.knockedBy : directKillerId;
            GasZoneManager.tryAutoUnequipGasMask(sp, true);
            clearDowned(sp); // Возвращает основное оружие ДО смерти / отправки в ГУЛАГ!
            if (TeamManager.onPlayerFinalDeath(sp, killerId)) {
                event.setCanceled(true);
            }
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
        event.getEntity().getPersistentData().remove(DOWNED_INV_BACKUP_KEY);
        event.getEntity().getPersistentData().remove(DOWNED_SEL_BACKUP_KEY);
        DOWNED_PLAYERS.remove(event.getEntity().getUUID());
        ACTIVE_ALLY_REVIVES.remove(event.getEntity().getUUID());
        UAV_TICKS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            cancelAllyRevive(sp);
            clearDowned(sp); // Гарантированно возвращает основное оружие при выходе!
        }
        DOWNED_PLAYERS.remove(event.getEntity().getUUID());
        UAV_TICKS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer tracked && event.getEntity() instanceof ServerPlayer viewer) {
            DownedState st = DOWNED_PLAYERS.get(tracked.getUUID());
            if (st != null) {
                boolean allyBusy = st.allyReviverId != null;
                ModMessages.sendToPlayer(new SyncDownedStateS2CPacket(
                        tracked.getId(), true, st.bleedoutTicks, allyBusy ? st.allyReviveTicks : st.selfReviveTicks,
                        st.selfReviving, allyBusy), viewer);
            }
        }
    }
}
