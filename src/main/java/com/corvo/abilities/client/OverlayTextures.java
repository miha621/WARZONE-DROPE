package com.corvo.abilities.client;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public class OverlayTextures {
    public static final ResourceLocation DARK_VISION_VIGNETTE =
            new ResourceLocation(CorvoAbilitiesMod.MOD_ID, "dark_vision_vignette");
    public static final ResourceLocation MASK_LENS_APERTURE =
            new ResourceLocation(CorvoAbilitiesMod.MOD_ID, "mask_lens_aperture");

    private static boolean registered = false;

    public static void ensureRegistered() {
        if (registered) return;
        registered = true;
        registerDarkVisionVignette();
        registerMaskLensAperture();
    }

    private static void registerDarkVisionVignette() {
        int size = 128;
        NativeImage img = new NativeImage(size, size, true);
        for (int y = 0; y < size; y++) {
            float ny = (y / (float) (size - 1)) * 2.0F - 1.0F;
            for (int x = 0; x < size; x++) {
                float nx = (x / (float) (size - 1)) * 2.0F - 1.0F;
                float dist = (float) Math.hypot(nx, ny);

                // Золотисто-дымчатая виньетка по краям + лёгкий тёплый фильтр в центре
                float edge = clamp01((dist - 0.38F) / 0.85F);
                float alphaF = 0.14F + edge * edge * 0.62F;

                int r = (int) (46 + (1.0F - edge) * 95);
                int g = (int) (36 + (1.0F - edge) * 70);
                int b = (int) (14 + (1.0F - edge) * 18);
                int a = (int) (clamp01(alphaF) * 255.0F);
                img.setPixelRGBA(x, y, abgr(r, g, b, a));
            }
        }
        Minecraft.getInstance().getTextureManager().register(DARK_VISION_VIGNETTE, new DynamicTexture(img));
    }

    private static void registerMaskLensAperture() {
        int size = 256;
        NativeImage img = new NativeImage(size, size, true);
        for (int y = 0; y < size; y++) {
            float ny = (y / (float) (size - 1)) * 2.0F - 1.0F;
            for (int x = 0; x < size; x++) {
                float nx = (x / (float) (size - 1)) * 2.0F - 1.0F;
                float dist = (float) Math.hypot(nx, ny);
                float angle = (float) Math.atan2(ny, nx);

                if (dist > 0.84F) {
                    // Внешний непрозрачный корпус окуляра
                    img.setPixelRGBA(x, y, abgr(7, 9, 13, 245));
                } else if (dist > 0.785F) {
                    // Состаренное латунное кольцо объектива
                    float sheen = 0.82F + 0.18F * (float) Math.sin(angle * 2.0F + 0.8F);
                    int r = (int) (178 * sheen);
                    int g = (int) (136 * sheen);
                    int b = (int) (62 * sheen);
                    img.setPixelRGBA(x, y, abgr(r, g, b, 240));
                } else if (dist > 0.76F) {
                    // Внутренний тёмный уплотнитель линзы
                    img.setPixelRGBA(x, y, abgr(18, 22, 26, 220));
                } else {
                    // Внутренняя оптика: лёгкое затемнение у краёв + стеклянный блик + тонкое кольцо дальномера
                    float edgeShade = clamp01((dist - 0.50F) / 0.28F);
                    float glassAlpha = edgeShade * edgeShade * 0.42F;

                    // Тонкое внутреннее измерительное кольцо
                    float reticleRing = Math.abs(dist - 0.42F);
                    if (reticleRing < 0.006F && (Math.abs(nx) < 0.36F || Math.abs(ny) < 0.36F)) {
                        img.setPixelRGBA(x, y, abgr(208, 166, 82, 145));
                        continue;
                    }

                    // Диагональный оптический блик стекла в верхнем левом секторе
                    float glintDist = (float) Math.hypot(nx + 0.36F, ny + 0.36F);
                    if (glintDist < 0.22F && dist < 0.72F) {
                        float gStrength = (1.0F - glintDist / 0.22F) * 0.12F;
                        img.setPixelRGBA(x, y, abgr(180, 230, 255, (int) (gStrength * 255.0F)));
                        continue;
                    }

                    if (glassAlpha > 0.01F) {
                        img.setPixelRGBA(x, y, abgr(10, 20, 28, (int) (glassAlpha * 255.0F)));
                    } else {
                        img.setPixelRGBA(x, y, 0);
                    }
                }
            }
        }
        Minecraft.getInstance().getTextureManager().register(MASK_LENS_APERTURE, new DynamicTexture(img));
    }

    private static float clamp01(float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }

    private static int abgr(int r, int g, int b, int a) {
        return ((a & 0xFF) << 24) | ((b & 0xFF) << 16) | ((g & 0xFF) << 8) | (r & 0xFF);
    }
}
