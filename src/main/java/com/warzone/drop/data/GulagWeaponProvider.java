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
 * Генератор честного случайного оружия по классам для дуэли в ГУЛАГе (Warzone v3.0.0):
 * - Выбирает случайный класс: Пистолеты / ПП (SMG) / Штурмовые (AR) / Дробовики / Снайперские-DMR.
 * - Выдаёт стандартный (стоковый) ствол из TaCZ (tacz:modern_kinetic_gun) БЕЗ единого обвеса,
 *   с заряженным магазином в стволе + 2 или 3 полных запасных магазина патронов (tacz:ammo)!
 * - Через мягкую рефлексию проверяет реально загруженные стандартные стволы в TimelessAPI (TaCZ),
 *   а при отсутствии TaCZ автоматически выдаёт симметричный ванильный боекомплект (арбалет + меч).
 */
public class GulagWeaponProvider {
    private static final Random RNG = new Random();

    public record StockGunSpec(String className, String gunId, String displayName, String ammoId, int magSize, String fireMode) {}

    public record RolledLoadout(StockGunSpec spec, int spareMags, boolean usingTacz) {
        public String getHudLabel() {
            return spec.className + ": " + spec.displayName + " (+" + spareMags + " маг.)";
        }
    }

    // Стандартные стоковые стволы из базового ганпака TaCZ 1.20.1, разбитые по 5 классам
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
        int spareMags = 2 + RNG.nextInt(2); // 2 или 3 запасных магазина!

        if (gunItem == null || gunItem == Items.AIR || ammoItem == null || ammoItem == Items.AIR) {
            return new RolledLoadout(VANILLA_FALLBACK, spareMags, false);
        }

        // Выбираем случайный класс оружия (0..4)
        int classIdx = RNG.nextInt(STOCK_CLASSES.length);
        StockGunSpec[] classPool = STOCK_CLASSES[classIdx];

        // Проверяем через TimelessAPI (если доступно), какие стоковые пушки этого класса точно загружены
        List<StockGunSpec> verified = new ArrayList<>();
        for (StockGunSpec candidate : classPool) {
            StockGunSpec resolved = resolveFromTaczApi(candidate);
            if (resolved != null) {
                verified.add(resolved);
            }
        }

        StockGunSpec chosen;
        if (!verified.isEmpty()) {
            chosen = verified.get(RNG.nextInt(verified.size()));
        } else {
            chosen = classPool[RNG.nextInt(classPool.length)];
        }
        return new RolledLoadout(chosen, spareMags, true);
    }

    /**
     * Выдаёт игроку в ЧИСТЫЙ инвентарь ровно 1 стоковый ствол TaCZ (без обвесов) + 2–3 магазина патронов!
     */
    public static void equipDuelLoadout(ServerPlayer player, RolledLoadout loadout) {
        player.getInventory().clearContent();

        if (!loadout.usingTacz) {
            ItemStack xbow = new ItemStack(Items.CROSSBOW);
            player.getInventory().setItem(0, xbow);
            player.getInventory().setItem(1, new ItemStack(Items.IRON_SWORD));
            player.getInventory().setItem(2, new ItemStack(Items.ARROW, 12 * loadout.spareMags));
            player.getInventory().selected = 0;
            player.inventoryMenu.broadcastChanges();
            return;
        }

        Item gunItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "modern_kinetic_gun"));
        Item ammoItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "ammo"));
        if (gunItem == null || ammoItem == null) return;

        StockGunSpec s = loadout.spec;

        // 1. Стоковый ствол TaCZ: GunId + полный магазин в стволе + патрон в патроннике, НОЛЬ тегов обвесов!
        ItemStack gunStack = new ItemStack(gunItem, 1);
        CompoundTag gunTag = gunStack.getOrCreateTag();
        gunTag.putString("GunId", s.gunId);
        gunTag.putInt("GunCurrentAmmoCount", Math.max(1, s.magSize));
        gunTag.putBoolean("HasBulletInBarrel", true);
        gunTag.putString("GunFireMode", s.fireMode);
        player.getInventory().setItem(0, gunStack);

        // 2. 2-3 полных запасных магазина патронов (разбиваем по maxStackSize, чтобы ничего не пропало)
        int totalSpareAmmo = Math.max(4, s.magSize * loadout.spareMags);
        int maxStack = Math.max(1, ammoItem.getMaxStackSize(new ItemStack(ammoItem)));
        int slot = 1;
        while (totalSpareAmmo > 0 && slot < 36) {
            int give = Math.min(totalSpareAmmo, maxStack);
            ItemStack ammoStack = new ItemStack(ammoItem, give);
            ammoStack.getOrCreateTag().putString("AmmoId", s.ammoId);
            player.getInventory().setItem(slot++, ammoStack);
            totalSpareAmmo -= give;
        }

        player.getInventory().selected = 0;
        player.inventoryMenu.broadcastChanges();
    }

    /**
     * Мягкая рефлексия в com.tacz.guns.api.TimelessAPI: проверяет наличие стокового GunId
     * и при возможности читает его точный ammoId и размер магазина из GunData.
     */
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
            // Если версия TaCZ отличается — используем проверенные стандартные параметры spec!
            return spec;
        }
        return spec;
    }
}
