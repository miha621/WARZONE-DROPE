package com.warzone.drop.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Генератор оружия для дуэли в ГУЛАГе (Warzone v3.4.0):
 * - Случайный класс оружия (Пистолеты / ПП / Штурмовые / Дробовики / Снайперские-DMR),
 *   стандартный стоковый ствол из TaCZ без обвесов.
 * - В слоте 0 лежит заряженный ствол; в слоте 1 лежат ВСЕ 3 запасных магазина
 *   в ОДНОМ слоте (через tacz:ammo_box или единый стак tacz:ammo) — инвентарь не захламляется!
 */
public class GulagWeaponProvider {
    private static final Random RNG = new Random();
    public static final int GULAG_SPARE_MAGS = 3;

    public record StockGunSpec(String className, String gunId, String displayName, String ammoId, int magSize, String fireMode) {}

    public record RolledLoadout(StockGunSpec spec, int spareMags, boolean usingTacz) {
        public String getHudLabel() {
            return spec.className + ": " + spec.displayName + " (+" + spareMags + " маг.)";
        }
    }

    private static final StockGunSpec[][] STOCK_CLASSES = {
            // Класс 0: ПИСТОЛЕТЫ
            {
                    new StockGunSpec("ПИСТОЛЕТ", "tacz:glock_17", "Glock 17", "tacz:9mm", 17, "SEMI"),
                    new StockGunSpec("ПИСТОЛЕТ", "tacz:m1911",   "M1911",    "tacz:45acp", 7, "SEMI"),
                    new StockGunSpec("ПИСТОЛЕТ", "tacz:deagle",  "Desert Eagle", "tacz:50ae", 7, "SEMI"),
                    new StockGunSpec("ПИСТОЛЕТ", "tacz:p320",    "P320",     "tacz:9mm", 12, "SEMI"),
                    new StockGunSpec("ПИСТОЛЕТ", "tacz:cz75",    "CZ 75",    "tacz:9mm", 16, "SEMI")
            },
            // Класс 1: ПП (SMG)
            {
                    new StockGunSpec("ПП (SMG)", "tacz:mp5a5",    "MP5A5",     "tacz:9mm", 30, "AUTO"),
                    new StockGunSpec("ПП (SMG)", "tacz:ump45",    "UMP-45",    "tacz:45acp", 25, "AUTO"),
                    new StockGunSpec("ПП (SMG)", "tacz:uzi",      "UZI",       "tacz:9mm", 25, "AUTO"),
                    new StockGunSpec("ПП (SMG)", "tacz:vector45", "Vector .45","tacz:45acp", 25, "AUTO"),
                    new StockGunSpec("ПП (SMG)", "tacz:p90",      "P90",       "tacz:57x28", 50, "AUTO")
            },
            // Класс 2: ШТУРМОВЫЕ ВИНТОВКИ (AR)
            {
                    new StockGunSpec("ШТУРМОВАЯ", "tacz:ak47",   "AK-47",    "tacz:762x39", 30, "AUTO"),
                    new StockGunSpec("ШТУРМОВАЯ", "tacz:m4a1",   "M4A1",     "tacz:556x45", 30, "AUTO"),
                    new StockGunSpec("ШТУРМОВАЯ", "tacz:scar_l", "SCAR-L",   "tacz:556x45", 30, "AUTO"),
                    new StockGunSpec("ШТУРМОВАЯ", "tacz:hk416d", "HK416D",   "tacz:556x45", 30, "AUTO"),
                    new StockGunSpec("ШТУРМОВАЯ", "tacz:aug",    "AUG A1",   "tacz:556x45", 30, "AUTO")
            },
            // Класс 3: ДРОБОВИКИ
            {
                    new StockGunSpec("ДРОБОВИК", "tacz:m870",     "Remington M870", "tacz:12g", 6, "SEMI"),
                    new StockGunSpec("ДРОБОВИК", "tacz:db_short", "Обрез DB-Short", "tacz:12g", 2, "SEMI"),
                    new StockGunSpec("ДРОБОВИК", "tacz:db_long",  "Двустволка DB",  "tacz:12g", 2, "SEMI"),
                    new StockGunSpec("ДРОБОВИК", "tacz:aa12",     "AA-12",          "tacz:12g", 8, "AUTO")
            },
            // Класс 4: СНАЙПЕРСКИЕ / DMR
            {
                    new StockGunSpec("СНАЙПЕР / DMR", "tacz:sks_tactical", "SKS",    "tacz:762x39", 10, "SEMI"),
                    new StockGunSpec("СНАЙПЕР / DMR", "tacz:m700",         "M700",   "tacz:308", 5, "SEMI"),
                    new StockGunSpec("СНАЙПЕР / DMR", "tacz:ai_awp",       "AWP",    "tacz:338", 5, "SEMI"),
                    new StockGunSpec("СНАЙПЕР / DMR", "tacz:mk14",         "Mk14 EBR","tacz:308", 20, "SEMI")
            }
    };

    private static final StockGunSpec VANILLA_FALLBACK =
            new StockGunSpec("АРБАЛЕТ", "minecraft:crossbow", "Тактический арбалет", "minecraft:arrow", 12, "SEMI");

    public static RolledLoadout rollRandomClassLoadout() {
        Item gunItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "modern_kinetic_gun"));
        Item ammoItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "ammo"));

        if (gunItem == null || gunItem == Items.AIR || ammoItem == null || ammoItem == Items.AIR) {
            return new RolledLoadout(VANILLA_FALLBACK, GULAG_SPARE_MAGS, false);
        }

        int classIdx = RNG.nextInt(STOCK_CLASSES.length);
        StockGunSpec[] classPool = STOCK_CLASSES[classIdx];

        List<StockGunSpec> verified = new ArrayList<>();
        for (StockGunSpec candidate : classPool) {
            StockGunSpec resolved = resolveFromTaczApi(candidate);
            if (resolved != null) {
                verified.add(resolved);
            }
        }

        StockGunSpec chosen = !verified.isEmpty()
                ? verified.get(RNG.nextInt(verified.size()))
                : classPool[RNG.nextInt(classPool.length)];
        return new RolledLoadout(chosen, GULAG_SPARE_MAGS, true);
    }

    /**
     * Выдаёт игроку в чистый инвентарь:
     * - Слот 0: 1 стоковый ствол TaCZ (заряженный, без обвесов)
     * - Слот 1: ровно 3 полных запасных магазина патронов, сложенных в ОДИН слот!
     */
    public static void equipDuelLoadout(ServerPlayer player, RolledLoadout loadout) {
        player.getInventory().clearContent();

        if (!loadout.usingTacz) {
            player.getInventory().setItem(0, new ItemStack(Items.CROSSBOW));
            player.getInventory().setItem(1, new ItemStack(Items.ARROW, 36));
            player.getInventory().setItem(2, new ItemStack(Items.IRON_SWORD));
            player.getInventory().selected = 0;
            player.inventoryMenu.broadcastChanges();
            return;
        }

        Item gunItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "modern_kinetic_gun"));
        Item ammoItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "ammo"));
        Item ammoBoxItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "ammo_box"));
        if (gunItem == null || ammoItem == null) return;

        StockGunSpec s = loadout.spec;

        // 1. Стоковый ствол TaCZ в слот 0
        ItemStack gunStack = new ItemStack(gunItem, 1);
        CompoundTag gunTag = gunStack.getOrCreateTag();
        gunTag.putString("GunId", s.gunId);
        gunTag.putInt("GunCurrentAmmoCount", Math.max(1, s.magSize));
        gunTag.putBoolean("HasBulletInBarrel", true);
        gunTag.putString("GunFireMode", s.fireMode);
        player.getInventory().setItem(0, gunStack);

        // 2. Все 3 запасных магазина складываем строго в ОДИН слот (слот 1)!
        int totalSpareAmmo = Math.max(6, s.magSize * loadout.spareMags);
        if (ammoBoxItem != null && ammoBoxItem != Items.AIR) {
            ItemStack boxStack = new ItemStack(ammoBoxItem, 1);
            CompoundTag boxTag = boxStack.getOrCreateTag();
            boxTag.putInt("Level", 0);
            boxTag.putString("AmmoId", s.ammoId);
            boxTag.putInt("AmmoCount", totalSpareAmmo);
            player.getInventory().setItem(1, boxStack);
        } else {
            // Запасной вариант — единым стаком патронов в слоте 1 (до 127 шт. без разбивки по слотам)
            ItemStack ammoStack = new ItemStack(ammoItem, Math.min(127, totalSpareAmmo));
            ammoStack.getOrCreateTag().putString("AmmoId", s.ammoId);
            player.getInventory().setItem(1, ammoStack);
        }

        player.getInventory().selected = 0;
        player.inventoryMenu.broadcastChanges();
    }


    /**
     * Выдаёт нокнутому игроку пистолет последнего шанса (вместо основного оружия):
     * - Слот 0: заряженный пистолет TaCZ (Glock 17 / M1911 / P320) или арбалет, если TaCZ не стоит.
     * - Слот 1: 2 запасных магазина в одном слоте.
     */
    public static void equipDownedPistol(ServerPlayer player) {
        Item gunItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "modern_kinetic_gun"));
        Item ammoItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "ammo"));
        Item ammoBoxItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "ammo_box"));

        if (gunItem == null || gunItem == Items.AIR || ammoItem == null || ammoItem == Items.AIR) {
            player.getInventory().setItem(0, new ItemStack(Items.CROSSBOW));
            player.getInventory().setItem(1, new ItemStack(Items.ARROW, 12));
            player.getInventory().selected = 0;
            player.inventoryMenu.broadcastChanges();
            return;
        }

        StockGunSpec[] pistols = STOCK_CLASSES[0];
        StockGunSpec chosen = null;
        for (StockGunSpec p : pistols) {
            StockGunSpec resolved = resolveFromTaczApi(p);
            if (resolved != null) {
                chosen = resolved;
                break;
            }
        }
        if (chosen == null) chosen = pistols[0];

        ItemStack gunStack = new ItemStack(gunItem, 1);
        CompoundTag gunTag = gunStack.getOrCreateTag();
        gunTag.putString("GunId", chosen.gunId);
        gunTag.putInt("GunCurrentAmmoCount", Math.max(1, chosen.magSize));
        gunTag.putBoolean("HasBulletInBarrel", true);
        gunTag.putString("GunFireMode", chosen.fireMode);
        player.getInventory().setItem(0, gunStack);

        int spare = Math.max(8, chosen.magSize * 2);
        if (ammoBoxItem != null && ammoBoxItem != Items.AIR) {
            ItemStack box = new ItemStack(ammoBoxItem, 1);
            CompoundTag bt = box.getOrCreateTag();
            bt.putInt("Level", 0);
            bt.putString("AmmoId", chosen.ammoId);
            bt.putInt("AmmoCount", spare);
            player.getInventory().setItem(1, box);
        } else {
            ItemStack am = new ItemStack(ammoItem, Math.min(64, spare));
            am.getOrCreateTag().putString("AmmoId", chosen.ammoId);
            player.getInventory().setItem(1, am);
        }
        player.getInventory().selected = 0;
        player.inventoryMenu.broadcastChanges();
    }

    private static StockGunSpec resolveFromTaczApi(StockGunSpec spec) {
        try {
            Class<?> apiClass = Class.forName("com.tacz.guns.api.TimelessAPI");
            Method getIdx = apiClass.getMethod("getCommonGunIndex", ResourceLocation.class);
            Object optObj = getIdx.invoke(null, new ResourceLocation(spec.gunId));
            if (optObj instanceof Optional<?> opt) {
                if (opt.isEmpty()) return null;
                Object gunIndex = opt.get();
                Object gunData = gunIndex.getClass().getMethod("getGunData").invoke(gunIndex);
                String ammoId = spec.ammoId;
                int magSize = spec.magSize;
                try {
                    Object ammoRl = gunData.getClass().getMethod("getAmmoId").invoke(gunData);
                    if (ammoRl != null) ammoId = ammoRl.toString();
                } catch (Throwable ignored) {}
                try {
                    Object amt = gunData.getClass().getMethod("getAmmoAmount").invoke(gunData);
                    if (amt instanceof Integer iv && iv > 0) magSize = iv;
                } catch (Throwable ignored) {}
                return new StockGunSpec(spec.className, spec.gunId, spec.displayName, ammoId, magSize, spec.fireMode);
            }
        } catch (Throwable ignored) {
            return spec;
        }
        return spec;
    }
}
