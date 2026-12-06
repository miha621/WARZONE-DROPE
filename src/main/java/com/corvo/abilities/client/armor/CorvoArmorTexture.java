package com.corvo.abilities.client.armor;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.Random;

/**
 * 256x256 мрачный, тёмный и зловещий текстурный атлас брони Корво Аттано:
 * обсидиановое сукно, смоляная кожа, тёмно-пепельный поддоспешник,
 * глубокий цвет запёкшейся крови на подкладке, потемневшая бронза и воронёная сталь.
 */
public class CorvoArmorTexture {
    public static final ResourceLocation TEXTURE_LOCATION =
            new ResourceLocation(CorvoAbilitiesMod.MOD_ID, "corvo_armor_dynamic");

    private static boolean registered = false;

    public static ResourceLocation getLocation() {
        ensureRegistered();
        return TEXTURE_LOCATION;
    }

    public static void ensureRegistered() {
        if (registered) return;
        registered = true;

        NativeImage img = new NativeImage(256, 256, true);
        Random rng = new Random(1837666L);

        // Зона 1 (0..63, 0..63): Почти чёрное обсидиановое сукно пальто с грубым переплетением
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int twill = ((x + y) % 4 == 0) ? 4 : (((x + y) % 4 == 2) ? -4 : 0);
                int fold = (int) (Math.sin(x * 0.24 + y * 0.08) * 4);
                int grain = rng.nextInt(5) - 2;
                int r = clamp(15 + twill + fold + grain, 7, 29);
                int g = clamp(16 + twill + fold + grain, 8, 31);
                int b = clamp(21 + twill + fold + grain, 10, 38);
                img.setPixelRGBA(x, y, abgr(r, g, b, 255));
            }
        }

        // Зона 2 (64..127, 0..63): Смоляно-чёрная потёртая кожа ассасина с царапинами
        for (int y = 0; y < 64; y++) {
            for (int x = 64; x < 128; x++) {
                int pebble = ((x * 7 + y * 13) % 11 == 0) ? 5 : -3;
                int scuff = (rng.nextInt(65) == 0) ? 16 : 0;
                int grain = rng.nextInt(7) - 3;
                int r = clamp(18 + pebble + scuff + grain, 8, 42);
                int g = clamp(17 + pebble + scuff + grain, 8, 39);
                int b = clamp(19 + pebble + scuff + grain, 9, 43);
                img.setPixelRGBA(x, y, abgr(r, g, b, 255));
            }
        }

        // Зона 3 (128..191, 0..63): Тёмный стёганый ромбами поддоспешник
        for (int y = 0; y < 64; y++) {
            for (int x = 128; x < 192; x++) {
                int lx = x - 128;
                int ly = y;
                boolean stitch = ((lx + ly) % 8 == 0) || ((lx - ly + 64) % 8 == 0);
                int pad = stitch ? -12 : 5;
                int noise = rng.nextInt(5) - 2;
                int r = clamp(24 + pad + noise, 9, 40);
                int g = clamp(25 + pad + noise, 10, 42);
                int b = clamp(30 + pad + noise, 12, 48);
                img.setPixelRGBA(x, y, abgr(r, g, b, 255));
            }
        }

        // Зона 4 (192..255, 0..63): Глубокий зловещий тёмно-багровый (запёкшаяся кровь) на подкладке
        for (int y = 0; y < 64; y++) {
            for (int x = 192; x < 256; x++) {
                int wave = (int) (Math.sin(x * 0.25 + y * 0.12) * 8);
                int noise = rng.nextInt(7) - 3;
                int r = clamp(76 + wave + noise, 42, 112);
                int g = clamp(11 + wave / 4 + noise / 2, 5, 22);
                int b = clamp(15 + wave / 4 + noise / 2, 7, 26);
                img.setPixelRGBA(x, y, abgr(r, g, b, 255));
            }
        }

        // Зона 5 (0..63, 64..127): Мрачная потемневшая бронза / окисленное старое золото
        for (int y = 64; y < 128; y++) {
            for (int x = 0; x < 64; x++) {
                int sheen = (int) (Math.sin((x + y) * 0.28) * 14);
                int etch = (x % 6 == 0 && y % 6 == 0) ? -22 : 0;
                int noise = rng.nextInt(9) - 4;
                int r = clamp(128 + sheen + etch + noise, 66, 174);
                int g = clamp(92 + sheen + etch + noise, 46, 134);
                int b = clamp(38 + sheen / 2 + etch / 2 + noise, 18, 72);
                img.setPixelRGBA(x, y, abgr(r, g, b, 255));
            }
        }

        // Зона 6 (64..127, 64..127): Почерневшая воронёная сталь со следами битв
        for (int y = 64; y < 128; y++) {
            for (int x = 64; x < 128; x++) {
                int brush = (int) (Math.sin(x * 0.42 + y * 0.09) * 8);
                int scratch = (rng.nextInt(55) == 0) ? 28 : 0;
                int noise = rng.nextInt(9) - 4;
                int v = clamp(54 + brush + scratch + noise, 24, 108);
                img.setPixelRGBA(x, y, abgr(v, clamp(v + 2, 0, 255), clamp(v + 6, 0, 255), 255));
            }
        }

        // Зона 7 (128..191, 64..127): Обожжённая тёмная кожа подсумков и ремней
        for (int y = 64; y < 128; y++) {
            for (int x = 128; x < 192; x++) {
                int lx = x - 128;
                int ly = y - 64;
                int seam = (lx % 8 == 0 || ly % 8 == 0) ? -9 : 3;
                int noise = rng.nextInt(7) - 3;
                int r = clamp(42 + seam + noise, 20, 66);
                int g = clamp(25 + seam + noise, 11, 42);
                int b = clamp(17 + seam / 2 + noise, 8, 30);
                img.setPixelRGBA(x, y, abgr(r, g, b, 255));
            }
        }

        // Зона 8 (192..255, 64..127): Холодное призрачное свечение флаконов Бездны/Пьеро
        for (int y = 64; y < 128; y++) {
            for (int x = 192; x < 256; x++) {
                int lx = (x - 192) % 8;
                int ly = (y - 64) % 8;
                boolean highlight = (lx == 2 && ly >= 1 && ly <= 5);
                if (highlight) {
                    img.setPixelRGBA(x, y, abgr(175, 238, 255, 255));
                } else {
                    int glow = (int) (Math.sin(ly * 0.6) * 18);
                    int r = clamp(18 + glow / 2, 8, 52);
                    int g = clamp(128 + glow, 76, 190);
                    int b = clamp(185 + glow, 125, 235);
                    img.setPixelRGBA(x, y, abgr(r, g, b, 255));
                }
            }
        }

        // Нижняя половина: чёрная рифлёная подошва и тёмное серебро отделки
        for (int y = 128; y < 256; y++) {
            for (int x = 0; x < 128; x++) {
                int tread = ((x % 4 < 2) ^ (y % 4 < 2)) ? 6 : -5;
                int v = clamp(14 + tread + rng.nextInt(5) - 2, 5, 26);
                img.setPixelRGBA(x, y, abgr(v, v, v + 2, 255));
            }
            for (int x = 128; x < 256; x++) {
                int glint = (int) (Math.sin(x * 0.3 + y * 0.3) * 12);
                int v = clamp(122 + glint + rng.nextInt(9) - 4, 86, 164);
                img.setPixelRGBA(x, y, abgr(v, v, clamp(v + 6, 0, 255), 255));
            }
        }

        DynamicTexture texture = new DynamicTexture(img);
        Minecraft.getInstance().getTextureManager().register(TEXTURE_LOCATION, texture);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int abgr(int r, int g, int b, int a) {
        return ((a & 0xFF) << 24) | ((b & 0xFF) << 16) | ((g & 0xFF) << 8) | (r & 0xFF);
    }
}
