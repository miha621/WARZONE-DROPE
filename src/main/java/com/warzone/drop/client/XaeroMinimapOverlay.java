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
 * Точная интеграция с Xaero's Minimap 1.20.1 (Warzone v3.7.1):
 * - Корректно находит инстанс XaeroMinimap / HudMod во всех версиях 23.x–25.x.
 * - Читает реальные настройки Xaero: размер (minimapSize), масштаб (minimapScale),
 *   форму (квадрат/круг), привязку к северу (lockNorth) и реальный зум (getZoom / double[] / float[]).
 * - Точная формула координат Xaero: mapSizeGui = (minimapSize / 2) * (effScale / guiScale),
 *   pxPerBlock = (zoom / 2) * (effScale / guiScale) -> значки точно совпадают с рельефом миникарты!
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
    private static Method mGetMinimap = null;
    private static Field fHideMinimap = null;
    private static Method mGetMinimapSize = null;
    private static Field fMinimapSize = null;
    private static Method mGetMinimapScale = null;
    private static Field fMinimapScale = null;
    private static Method mGetMinimapShape = null;
    private static Field fMinimapShape = null;
    private static Method mGetLockNorth2 = null;
    private static Method mGetLockNorth0 = null;
    private static Field fLockNorth = null;
    private static Method mGetZoom = null;
    private static Field fZoom = null;
    private static Field fZooms = null;

    private static void ensureInit() {
        if (initialized) return;
        initialized = true;
        xaeroLoaded = ModList.get().isLoaded("xaerominimap") || ModList.get().isLoaded("xaerominimapfair");
        if (!xaeroLoaded) return;

        xaeroInstance = locateXaeroInstance();
        if (xaeroInstance == null) return;

        try {
            mGetSettings = findMethod(xaeroInstance.getClass(), "getSettings");
            if (mGetSettings != null) {
                Object settings = mGetSettings.invoke(xaeroInstance);
                if (settings != null) {
                    Class<?> sc = settings.getClass();
                    mGetMinimap = findMethod(sc, "getMinimap");
                    fHideMinimap = findField(sc, "minimap");
                    mGetMinimapSize = findMethod(sc, "getMinimapSize");
                    fMinimapSize = findField(sc, "minimapSize");
                    mGetMinimapScale = findMethod(sc, "getMinimapScale");
                    fMinimapScale = findField(sc, "minimapScale");
                    mGetMinimapShape = findMethod(sc, "getMinimapShape");
                    fMinimapShape = findField(sc, "minimapShape");
                    mGetLockNorth2 = findMethod(sc, "getLockNorth", int.class, int.class);
                    mGetLockNorth0 = findMethod(sc, "getLockNorth");
                    fLockNorth = findField(sc, "lockNorth");
                    mGetZoom = findMethod(sc, "getZoom");
                    fZoom = findField(sc, "zoom");
                    fZooms = findField(sc, "zooms");
                }
            }
        } catch (Throwable ignored) {}
    }

    private static Object locateXaeroInstance() {
        String[] classNames = {
                "xaero.minimap.XaeroMinimap",
                "xaero.common.HudMod",
                "xaero.hud.HudMod"
        };
        for (String clsName : classNames) {
            try {
                Class<?> cls = Class.forName(clsName);
                Method getInst = findMethod(cls, "getInstance");
                if (getInst != null) {
                    Object inst = getInst.invoke(null);
                    if (inst != null) return inst;
                }
                for (String fn : new String[]{"instance", "INSTANCE"}) {
                    Field f = findField(cls, fn);
                    if (f != null) {
                        Object inst = f.get(null);
                        if (inst != null) return inst;
                    }
                }
            } catch (Throwable ignored) {}
        }
        return null;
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

        // Дефолтные параметры Xaero's Minimap 1.20.1 (квадратная миникарта в левом верхнем углу, Lock North)
        int rawMinimapSize = 180;
        double minimapScale = 0.0; // 0 = Auto (равен guiScale)
        int shape = 0;             // 0 = квадрат, 1 = круг
        boolean lockNorth = true;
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
                        if (sz instanceof Number n && n.intValue() > 32) rawMinimapSize = n.intValue();
                    } else if (fMinimapSize != null) {
                        Object sz = fMinimapSize.get(settings);
                        if (sz instanceof Number n && n.intValue() > 32) rawMinimapSize = n.intValue();
                    }

                    if (mGetMinimapScale != null) {
                        Object sc = mGetMinimapScale.invoke(settings);
                        if (sc instanceof Number n && n.doubleValue() > 0.0) minimapScale = n.doubleValue();
                    } else if (fMinimapScale != null) {
                        Object sc = fMinimapScale.get(settings);
                        if (sc instanceof Number n && n.doubleValue() > 0.0) minimapScale = n.doubleValue();
                    }

                    if (mGetMinimapShape != null) {
                        Object sh = mGetMinimapShape.invoke(settings);
                        if (sh instanceof Number n) shape = n.intValue();
                    } else if (fMinimapShape != null) {
                        Object sh = fMinimapShape.get(settings);
                        if (sh instanceof Number n) shape = n.intValue();
                    }

                    if (mGetLockNorth2 != null) {
                        Object ln = mGetLockNorth2.invoke(settings, rawMinimapSize, shape);
                        if (ln instanceof Boolean b) lockNorth = b;
                    } else if (mGetLockNorth0 != null) {
                        Object ln = mGetLockNorth0.invoke(settings);
                        if (ln instanceof Boolean b) lockNorth = b;
                    } else if (fLockNorth != null) {
                        Object ln = fLockNorth.get(settings);
                        if (ln instanceof Boolean b) lockNorth = b;
                    }

                    boolean gotZoom = false;
                    if (mGetZoom != null) {
                        Object zObj = mGetZoom.invoke(settings);
                        if (zObj instanceof Number n && n.doubleValue() > 0.1) {
                            zoom = n.doubleValue();
                            gotZoom = true;
                        }
                    }
                    if (!gotZoom && fZoom != null && fZooms != null) {
                        Object zIdxObj = fZoom.get(settings);
                        Object zArrObj = fZooms.get(settings);
                        if (zIdxObj instanceof Number zIdxNum) {
                            int zIdx = zIdxNum.intValue();
                            if (zArrObj instanceof double[] dArr && zIdx >= 0 && zIdx < dArr.length) {
                                zoom = dArr[zIdx];
                            } else if (zArrObj instanceof float[] fArr && zIdx >= 0 && zIdx < fArr.length) {
                                zoom = fArr[zIdx];
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        if (!enabled) return;

        // Точный перевод размеров и масштаба Xaero's Minimap в GUI-пиксели!
        double effScale = (minimapScale > 0.0) ? minimapScale : guiScale;
        double scaleRatio = effScale / guiScale;
        float mapSizeGui = (float) ((rawMinimapSize * 0.5) * scaleRatio);
        float marginGui = 4.0F;
        float centerX = marginGui + mapSizeGui * 0.5F;
        float centerY = marginGui + mapSizeGui * 0.5F;
        float halfInner = mapSizeGui * 0.5F - 4.0F;
        if (halfInner < 12.0F) return;

        // 1 блок мира = (zoom / 2) * (effScale / guiScale) GUI-пикселей на миникарте Xaero!
        double pxPerBlock = Math.max(0.10, (zoom * 0.5) * scaleRatio);

        float pt = event.getPartialTick();
        double playerX = Mth.lerp(pt, player.xo, player.getX());
        double playerZ = Mth.lerp(pt, player.zo, player.getZ());

        // Для вращающейся миникарты (lockNorth == false):
        // В MC взгляд игрока: forward = (-sin(yaw), +cos(yaw)), right = (-cos(yaw), -sin(yaw)).
        // На экране вверх = -sy, вправо = +sx -> sx = -dx*cos - dz*sin, sy = dx*sin - dz*cos!
        double yawRad = lockNorth ? 0.0 : Math.toRadians(Mth.rotLerp(pt, player.yRotO, player.getYRot()));
        double cosY = Math.cos(yawRad);
        double sinY = Math.sin(yawRad);

        GuiGraphics g = event.getGuiGraphics();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // 1. Все неоткрытые ящики — единый нейтральный СЕРЫЙ значок ящика
        int crateDrawSize = 8;
        int crateHalf = crateDrawSize / 2;
        int[] bXs = ClientDropState.lootBoxXs;
        int[] bZs = ClientDropState.lootBoxZs;
        for (int i = 0; i < bXs.length; i++) {
            double dx = (bXs[i] + 0.5) - playerX;
            double dz = (bZs[i] + 0.5) - playerZ;
            double mx = lockNorth ? dx : (-dx * cosY - dz * sinY);
            double mz = lockNorth ? dz : ( dx * sinY - dz * cosY);
            float sx = (float) (mx * pxPerBlock);
            float sy = (float) (mz * pxPerBlock);
            if (!isInsideMinimap(sx, sy, halfInner, shape)) continue;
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
            double mx = lockNorth ? dx : (-dx * cosY - dz * sinY);
            double mz = lockNorth ? dz : ( dx * sinY - dz * cosY);
            float sx = (float) (mx * pxPerBlock);
            float sy = (float) (mz * pxPerBlock);
            if (!isInsideMinimap(sx, sy, halfInner, shape)) continue;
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
