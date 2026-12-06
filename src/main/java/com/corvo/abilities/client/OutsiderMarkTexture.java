package com.corvo.abilities.client;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public class OutsiderMarkTexture {
    public static final ResourceLocation TEXTURE_LOCATION =
            new ResourceLocation(CorvoAbilitiesMod.MOD_ID, "outsider_mark_dynamic");

    private static boolean registered = false;

    public static ResourceLocation getLocation() {
        ensureRegistered();
        return TEXTURE_LOCATION;
    }

    public static void ensureRegistered() {
        if (registered) return;
        registered = true;

        int size = 128;
        NativeImage img = new NativeImage(size, size, true);

        // Координаты штрихов стилизованной Метки Чужого в нормализованном пространстве [-1..1]
        float[][] segments = {
                // Основной вертикально-наклонный клинок (главная ось знака)
                {-0.18F, -0.84F,  0.10F,  0.84F, 0.042F},
                // Левая выгнутая дуга-лезвие
                {-0.18F, -0.84F, -0.62F, -0.10F, 0.036F},
                {-0.62F, -0.10F, -0.30F,  0.62F, 0.034F},
                // Правая острая дуга-крыло
                { 0.10F,  0.84F,  0.64F,  0.14F, 0.036F},
                { 0.64F,  0.14F,  0.22F, -0.58F, 0.032F},
                // Пересекающий диагональный росчерк
                {-0.76F,  0.34F,  0.74F, -0.34F, 0.034F},
                // Боковые острые штрихи
                {-0.76F,  0.34F, -0.44F,  0.54F, 0.026F},
                { 0.74F, -0.34F,  0.46F, -0.62F, 0.026F},
                // Внутренние грани центральной руны
                {-0.26F,  0.00F,  0.00F,  0.28F, 0.028F},
                { 0.00F,  0.28F,  0.26F,  0.00F, 0.028F},
                { 0.26F,  0.00F,  0.00F, -0.28F, 0.028F},
                { 0.00F, -0.28F, -0.26F,  0.00F, 0.028F}
        };

        for (int py = 0; py < size; py++) {
            float ny = (py / (float) (size - 1)) * 2.0F - 1.0F;
            for (int px = 0; px < size; px++) {
                float nx = (px / (float) (size - 1)) * 2.0F - 1.0F;

                float minDist = 10.0F;
                float coreIntensity = 0.0F;

                for (float[] seg : segments) {
                    float d = distToSegment(nx, ny, seg[0], seg[1], seg[2], seg[3]);
                    float halfW = seg[4];
                    float edge = d - halfW;
                    if (edge < minDist) minDist = edge;
                    float localCore = smoothstep(0.025F, -0.015F, edge);
                    if (localCore > coreIntensity) coreIntensity = localCore;
                }

                // Центральное малое кольцо руны
                float rCenter = (float) Math.hypot(nx, ny);
                float ringEdge = Math.abs(rCenter - 0.14F) - 0.022F;
                if (ringEdge < minDist) minDist = ringEdge;
                float ringCore = smoothstep(0.022F, -0.012F, ringEdge);
                if (ringCore > coreIntensity) coreIntensity = ringCore;

                // Мягкое внешнее свечение (ореол вокруг всех линий)
                float glow = (float) Math.exp(-Math.max(0.0F, minDist) * 9.5F) * 0.65F;
                float radialMask = smoothstep(0.98F, 0.70F, rCenter);
                glow *= radialMask;

                float alpha = Math.min(1.0F, coreIntensity + glow);
                if (alpha < 0.01F) {
                    img.setPixelRGBA(px, py, 0);
                } else {
                    // Белое раскалённое ядро + оттенок по краям (окрашивается через vertex color в рендерере)
                    int brightness = (int) (185 + 70 * coreIntensity);
                    int a = (int) (alpha * 255.0F);
                    img.setPixelRGBA(px, py, abgr(brightness, brightness, brightness, a));
                }
            }
        }

        DynamicTexture texture = new DynamicTexture(img);
        Minecraft.getInstance().getTextureManager().register(TEXTURE_LOCATION, texture);
    }

    private static float distToSegment(float px, float py, float x1, float y1, float x2, float y2) {
        float vx = x2 - x1;
        float vy = y2 - y1;
        float wx = px - x1;
        float wy = py - y1;
        float c1 = vx * wx + vy * wy;
        if (c1 <= 0.0F) return (float) Math.hypot(px - x1, py - y1);
        float c2 = vx * vx + vy * vy;
        if (c2 <= c1) return (float) Math.hypot(px - x2, py - y2);
        float b = c1 / c2;
        float bx = x1 + b * vx;
        float by = y1 + b * vy;
        return (float) Math.hypot(px - bx, py - by);
    }

    private static float smoothstep(float edge0, float edge1, float x) {
        float t = Math.max(0.0F, Math.min(1.0F, (x - edge0) / (edge1 - edge0)));
        return t * t * (3.0F - 2.0F * t);
    }

    private static int abgr(int r, int g, int b, int a) {
        return ((a & 0xFF) << 24) | ((b & 0xFF) << 16) | ((g & 0xFF) << 8) | (r & 0xFF);
    }
}
