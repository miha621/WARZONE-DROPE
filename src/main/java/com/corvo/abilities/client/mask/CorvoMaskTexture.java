package com.corvo.abilities.client.mask;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.Random;

/**
 * Мрачная, почерневшая и наводящая страх текстура 128x128 для 3D-маски Корво Аттано:
 * тёмная воронёная сталь с глубокими царапинами, угольно-чёрный капюшон,
 * окисленная тёмная бронза, пугающая чёрная пустота глазницы и холодный стальной оскал.
 */
public class CorvoMaskTexture {
    public static final ResourceLocation TEXTURE_LOCATION =
            new ResourceLocation(CorvoAbilitiesMod.MOD_ID, "corvo_mask_dynamic");

    private static boolean registered = false;

    public static ResourceLocation getLocation() {
        ensureRegistered();
        return TEXTURE_LOCATION;
    }

    public static void ensureRegistered() {
        if (registered) return;
        registered = true;

        NativeImage img = new NativeImage(128, 128, true);
        Random rng = new Random(730749L);

        // Зона 1 (0..63, 0..47): Почерневшая кованая сталь со шрамами от клинков и копотью
        for (int y = 0; y < 48; y++) {
            for (int x = 0; x < 64; x++) {
                int streak = (int) (Math.sin(x * 0.38 + y * 0.12) * 8);
                int grain = rng.nextInt(13) - 6;
                int deepScratch = (rng.nextInt(70) == 0) ? 32 : ((rng.nextInt(80) == 0) ? -18 : 0);
                int base = clamp(56 + streak + grain + deepScratch, 24, 108);
                img.setPixelRGBA(x, y, abgr(base, clamp(base + 1, 0, 255), clamp(base + 5, 0, 255), 255));
            }
        }

        // Зона 2 (64..127, 0..47): Глубокий угольно-чёрный мрачный капюшон
        for (int y = 0; y < 48; y++) {
            for (int x = 64; x < 128; x++) {
                int weave = ((x + y) % 3 == 0) ? -4 : 3;
                int noise = rng.nextInt(7) - 3;
                int r = clamp(15 + weave + noise, 8, 28);
                int g = clamp(15 + weave + noise, 8, 28);
                int b = clamp(18 + weave + noise, 10, 32);
                img.setPixelRGBA(x, y, abgr(r, g, b, 255));
            }
        }

        // Зона 3 (0..63, 48..95): Старая потемневшая бронза (окуляр, заклёпки)
        for (int y = 48; y < 96; y++) {
            for (int x = 0; x < 64; x++) {
                int sheen = (int) (Math.sin((x + y) * 0.28) * 14);
                int tarnish = (rng.nextInt(16) == 0) ? -22 : 0;
                int noise = rng.nextInt(11) - 5;
                int r = clamp(118 + sheen + tarnish + noise, 58, 165);
                int g = clamp(82 + sheen / 2 + tarnish + noise, 38, 122);
                int b = clamp(36 + sheen / 3 + noise, 16, 66);
                img.setPixelRGBA(x, y, abgr(r, g, b, 255));
            }
        }

        // Зона 4 (64..95, 48..95): Бездны чёрная сталь (провалы глазниц и пасти черепа)
        for (int y = 48; y < 96; y++) {
            for (int x = 64; x < 96; x++) {
                int noise = rng.nextInt(5) - 2;
                int v = clamp(9 + noise, 4, 18);
                img.setPixelRGBA(x, y, abgr(v, v, v + 2, 255));
            }
        }

        // Зона 5 (96..127, 48..95): Холодная пугающая линза с ледяным отблеском
        for (int y = 48; y < 96; y++) {
            for (int x = 96; x < 128; x++) {
                int lx = (x - 96) % 8;
                int ly = (y - 48) % 8;
                boolean glint = (lx + ly == 4) || (lx == 2 && ly == 2);
                if (glint) {
                    img.setPixelRGBA(x, y, abgr(195, 240, 255, 255));
                } else {
                    int depth = ((lx - 4) * (lx - 4) + (ly - 4) * (ly - 4)) * 2;
                    int r = clamp(14 + depth, 8, 48);
                    int g = clamp(82 + depth, 42, 145);
                    int b = clamp(115 + depth, 68, 185);
                    img.setPixelRGBA(x, y, abgr(r, g, b, 255));
                }
            }
        }

        // Зона 6 (0..127, 96..127): Холодный заточенный металл решётки-челюсти и швов (контрастный на чёрном лице)
        for (int y = 96; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
                int stripe = (x % 3 == 0) ? 16 : -10;
                int noise = rng.nextInt(9) - 4;
                int v = clamp(134 + stripe + noise, 92, 182);
                img.setPixelRGBA(x, y, abgr(v, clamp(v + 2, 0, 255), clamp(v + 8, 0, 255), 255));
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
