package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Интеграция с Xaero's Minimap (верхний левый угол, Warzone v3.7.0):
 * - Станции покупок: значок тележки магазина (minimap_shop.png).
 * - Все ящики с лутом (синие и золотые): одинаковый СЕРЫЙ значок ящика (minimap_crate.png),
 *   чтобы нельзя было узнать редкость ящика по карте!
 * - Кэшированная рефлексия (1 раз при старте — 0 нагрузки на FPS, без жёсткой зависимости от Xaero).
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class XaeroMinimapOverlay {
    private static final ResourceLocation SHOP_ICON =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/gui/minimap_shop.png");
    private static final ResourceLocation CRATE_ICON =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/gui/minimap_crate.png");

    private static boolean initialized = false;
    private static boolean xaeroLoaded = false;

    private static Object xaeroInstance = null;
    private static Method mGetSettings = null;
    private static Method mGetMinimapSize = null;
    private static Method mGetMinimap = null;
    private static Method mGetLockNorth = null;
    private static Field fMinimapShape = null;
    private static Field fZoom = null;
    private static Field fZooms = null;
    private static Field fHideMinimap = null;

    private static void ensureInit() {
        if (initialized) return;
        initialized = true;
        xaeroLoaded = ModList.get().isLoaded("xaerominimap") || ModList.get().isLoaded("xaerominimapfair");
        if (!xaeroLoaded) return;

        try {
            Class<?> mainCls = Class.forName("xaero.minimap.XaeroMinimap");
            Field fInst = mainCls.getField("instance");
            xaeroInstance = fInst.get(null);
            if (xaeroInstance != null) {
                mGetSettings = findMethod(xaeroInstance.getClass(), "getSettings");
                if (mGetSettings != null) {
                    Object settings = mGetSettings.invoke(xaeroInstance);
                    if (settings != null) {
                        Class<?> sc = settings.getClass();
                        mGetMinimapSize = findMethod(sc, "getMinimapSize");
                        mGetMinimap = findMethod(sc, "getMinimap");
                        mGetLockNorth = findMethod(sc, "getLockNorth", int.class, int.class);
                        fMinimapShape = findField(sc, "minimapShape");
                        fZoom = findField(sc, "zoom");
                        fZooms = findField(sc, "zooms");
                        fHideMinimap = findField(sc, "minimap");
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private static Method findMethod(Class<?> cls, String name, Class<?>... params) {
        Class<?> c = cls;
        while (c != null) {
            try {
                Method m = c.getDeclaredMethod(name, params);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException ignored) {
                c = c.getSuperclass();
            }
        }
        return null;
    }

    private static Field findField(Class<?> cls, String name) {
        Class<?> c = cls;
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
                c = c.getSuperclass();
            }
        }
        return null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderGuiPost(RenderGuiEvent.Post event) {
        ensureInit();
        if (!xaeroLoaded) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.options.hideGui) return;
        if (CutsceneAndHudHandler.isAnyCutsceneRunningFast()) return;
        if (ClientDropState.lootShopXs.length == 0 && ClientDropState.lootBoxXs.length == 0) return;

        double guiScale = Math.max(1.0, mc.getWindow().getGuiScale());

        int rawMinimapSize = 180;
        int shape = 0;
        boolean lockNorth = false;
        double zoom = 2.0;
        boolean enabled = true;

        try {
            if (xaeroInstance != null && mGetSettings != null) {
                Object settings = mGetSettings.invoke(xaeroInstance);
                if (settings != null) {
                    if (mGetMinimap != null) {
                        Object en = mGetMinimap.invoke(settings);
                        if (en instanceof Boolean b) enabled = b;
                    } else if (fHideMinimap != null) {
                        Object en = fHideMinimap.get(settings);
                        if (en instanceof Boolean b) enabled = b;
                    }
                    if (!enabled) return;

                    if (mGetMinimapSize != null) {
                        Object sz = mGetMinimapSize.invoke(settings);
                        if (sz instanceof Integer iv && iv > 32) rawMinimapSize = iv;
                    }
                    if (fMinimapShape != null) {
                        Object sh = fMinimapShape.get(settings);
                        if (sh instanceof Integer iv) shape = iv;
                    }
                    if (mGetLockNorth != null) {
                        Object ln = mGetLockNorth.invoke(settings, rawMinimapSize, shape);
                        if (ln instanceof Boolean b) lockNorth = b;
                    }
                    if (fZoom != null && fZooms != null) {
                        Object zIdxObj = fZoom.get(settings);
                        Object zArrObj = fZooms.get(settings);
                        if (zIdxObj instanceof Integer zIdx && zArrObj instanceof float[] arr
                                && zIdx >= 0 && zIdx < arr.length) {
                            zoom = arr[zIdx];
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        if (!enabled) return;

        float mapSizeGui = (float) (rawMinimapSize / guiScale);
        float marginGui = (float) (6.0 / guiScale) + 2.0F;
        float centerX = marginGui + mapSizeGui * 0.5F;
        float centerY = marginGui + mapSizeGui * 0.5F;
        float halfSize = mapSizeGui * 0.5F - 5.0F;
        if (halfSize < 12.0F) return;

        double pxPerBlock = Math.max(0.15, zoom / guiScale);

        float pt = event.getPartialTick();
        double playerX = Mth.lerp(pt, player.xo, player.getX());
        double playerZ = Mth.lerp(pt, player.zo, player.getZ());

        double rotRad = lockNorth ? 0.0 : Math.toRadians(Mth.rotLerp(pt, player.yRotO, player.getYRot()) + 180.0F);
        double cosR = Math.cos(rotRad);
        double sinR = Math.sin(rotRad);

        GuiGraphics g = event.getGuiGraphics();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // 1. Все неоткрытые ящики — нейтральный СЕРЫЙ значок ящика
        int crateDrawSize = 8;
        int crateHalf = crateDrawSize / 2;
        int[] bXs = ClientDropState.lootBoxXs;
        int[] bZs = ClientDropState.lootBoxZs;
        for (int i = 0; i < bXs.length; i++) {
            double dx = (bXs[i] + 0.5) - playerX;
            double dz = (bZs[i] + 0.5) - playerZ;
            double rx = lockNorth ? dx : (dx * cosR + dz * sinR);
            double rz = lockNorth ? dz : (-dx * sinR + dz * cosR);
            float sx = (float) (rx * pxPerBlock);
            float sy = (float) (rz * pxPerBlock);
            if (!isInsideMinimap(sx, sy, halfSize, shape)) continue;
            g.blit(CRATE_ICON, Math.round(centerX + sx) - crateHalf, Math.round(centerY + sy) - crateHalf,
                    crateDrawSize, crateDrawSize, 0.0F, 0.0F, 16, 16, 16, 16);
        }

        // 2. Станции покупок — значок тележки из магазина
        int shopDrawSize = 10;
        int shopHalf = shopDrawSize / 2;
        int[] sXs = ClientDropState.lootShopXs;
        int[] sZs = ClientDropState.lootShopZs;
        for (int i = 0; i < sXs.length; i++) {
            double dx = (sXs[i] + 0.5) - playerX;
            double dz = (sZs[i] + 0.5) - playerZ;
            double rx = lockNorth ? dx : (dx * cosR + dz * sinR);
            double rz = lockNorth ? dz : (-dx * sinR + dz * cosR);
            float sx = (float) (rx * pxPerBlock);
            float sy = (float) (rz * pxPerBlock);
            if (!isInsideMinimap(sx, sy, halfSize, shape)) continue;
            g.blit(SHOP_ICON, Math.round(centerX + sx) - shopHalf, Math.round(centerY + sy) - shopHalf,
                    shopDrawSize, shopDrawSize, 0.0F, 0.0F, 16, 16, 16, 16);
        }

        RenderSystem.disableBlend();
    }

    private static boolean isInsideMinimap(float sx, float sy, float halfSize, int shape) {
        if (shape == 1) return (sx * sx + sy * sy) <= (halfSize * halfSize);
        return Math.abs(sx) <= halfSize && Math.abs(sy) <= halfSize;
    }
}
