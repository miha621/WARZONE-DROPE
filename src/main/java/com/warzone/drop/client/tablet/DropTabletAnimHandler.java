package com.warzone.drop.client.tablet;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.client.ClientDropState;
import com.warzone.drop.client.CutsceneAndHudHandler;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.sound.ModSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Анимация 3D Тактического планшета высадки от 1-го лица (Warzone v2.9.4):
 * - 0..10 тиков: персонаж поднимает 3D-планшет правой рукой (экран ещё ВЫКЛЮЧЕН — тёмное стекло).
 * - 10..24 тиков: левая рука персонажа (с реальным скином!) тянется к экрану и нажимает на него!
 * - 21..28 тиков: тактильный клик, экран вспыхивает загрузкой Warzone OS!
 * - 28+ тиков: на экране загорается яркое меню высадки с картой, левая рука плавно убирается!
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class DropTabletAnimHandler {
    private static final float TAP_TICK = 21.0F;
    private static final float MENU_READY_TICK = 28.0F;
    private static final float LEFT_ARM_DONE_TICK = 38.0F;

    private static boolean holdingTablet = false;
    private static int lastHotbarSlot = -1;
    private static int prevEquipTicks = 0;
    private static int equipTicks = 0;
    private static boolean playedTapSound = false;
    private static boolean playedBootSound = false;

    public static int getCurrentScreenMode() {
        if (!holdingTablet) return DropTabletModel.SCREEN_OFF;
        if (equipTicks < (int) TAP_TICK) return DropTabletModel.SCREEN_OFF;
        if (equipTicks < (int) MENU_READY_TICK) return DropTabletModel.SCREEN_BOOT;
        return DropTabletModel.SCREEN_MENU;
    }

    public static float getCurrentScreenBrightness() {
        if (!holdingTablet || equipTicks < (int) TAP_TICK) return 0.2F;
        if (equipTicks < (int) MENU_READY_TICK) {
            return Mth.clamp((equipTicks - TAP_TICK + 1.0F) / 4.0F, 0.35F, 1.0F);
        }
        return 1.0F;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            resetState();
            return;
        }

        boolean nowHolding = player.getMainHandItem().is(ModItems.DROP_TABLET.get()) || player.getMainHandItem().is(ModItems.TEST_TABLET.get());
        int curSlot = player.getInventory().selected;

        if (nowHolding) {
            if (!holdingTablet || curSlot != lastHotbarSlot) {
                // Только что взяли планшет в руки — запускаем анимацию с выключенным экраном!
                holdingTablet = true;
                lastHotbarSlot = curSlot;
                prevEquipTicks = 0;
                equipTicks = 0;
                playedTapSound = false;
                playedBootSound = false;
            } else {
                prevEquipTicks = equipTicks;
                if (equipTicks < 10000) equipTicks++;

                // Звук нажатия на экран левой рукой!
                if (!playedTapSound && equipTicks >= (int) TAP_TICK) {
                    playedTapSound = true;
                    player.playSound(ModSounds.PING_MARK.get(), 0.45F, 1.55F);
                }
                // Лёгкий звуковой сигнал включения меню на экране
                if (!playedBootSound && equipTicks >= (int) MENU_READY_TICK) {
                    playedBootSound = true;
                    player.playSound(ModSounds.BUY_CONFIRM.get(), 0.35F, 1.45F);
                }
            }
        } else {
            resetState();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        if (CutsceneAndHudHandler.isAnyCutsceneRunningFast()) return;
        if (ClientDropState.localDowned && ClientDropState.localSelfReviving) return;
        boolean isTestTab = player.getMainHandItem().is(ModItems.TEST_TABLET.get());
        if (!player.getMainHandItem().is(ModItems.DROP_TABLET.get()) && !isTestTab) return;

        float pt = event.getPartialTick();
        float t = Mth.lerp(pt, prevEquipTicks, equipTicks);

        // Пока левая рука участвует в анимации нажатия на экран — скрываем стандартный рендер второй руки
        if (event.getHand() == InteractionHand.OFF_HAND) {
            if (t < LEFT_ARM_DONE_TICK || player.getOffhandItem().isEmpty()) {
                event.setCanceled(true);
            }
            return;
        }

        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        event.setCanceled(true);

        PoseStack ps = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        int light = event.getPackedLight();

        // 1. Плавный подъём 3D-планшета в поле зрения игрока (0..10 тиков)
        float raise = smoothstep(Mth.clamp(t / 10.0F, 0.0F, 1.0F));
        // Лёгкая физическая отдача планшета в момент нажатия пальцем на экран (19..25 тиков)!
        float tapRecoil = (t >= 19.0F && t <= 26.0F)
                ? Mth.sin(((t - 19.0F) / 7.0F) * (float) Math.PI)
                : 0.0F;

        float age = player.tickCount + pt;
        float swayX = Mth.sin(age * 0.055F) * 0.008F * raise;
        float swayY = Mth.cos(age * 0.085F) * 0.006F * raise;

        // Определяем фазу экрана (ВЫКЛ -> ЗАГРУЗКА -> ВКЛЮЧЁННОЕ МЕНЮ!)
        int screenMode;
        float screenBright;
        if (t < TAP_TICK) {
            screenMode = DropTabletModel.SCREEN_OFF;
            screenBright = 1.0F;
        } else if (t < MENU_READY_TICK) {
            screenMode = DropTabletModel.SCREEN_BOOT;
            screenBright = Mth.clamp((t - TAP_TICK) / 3.5F, 0.35F, 1.0F);
        } else {
            screenMode = DropTabletModel.SCREEN_MENU;
            screenBright = Mth.clamp(0.65F + (t - MENU_READY_TICK) / 4.0F * 0.35F, 0.65F, 1.0F);
        }

        // --- А. ОТРИСОВКА 3D ТАКТИЧЕСКОГО ПЛАНШЕТА ---
        ps.pushPose();
        float tabX = Mth.lerp(raise, 0.36F, 0.12F) + swayX;
        float tabY = Mth.lerp(raise, -0.78F, -0.14F) + swayY - tapRecoil * 0.015F;
        float tabZ = Mth.lerp(raise, -0.68F, -0.82F) - tapRecoil * 0.032F;

        ps.translate(tabX, tabY, tabZ);
        ps.mulPose(Axis.YP.rotationDegrees(Mth.lerp(raise, -36.0F, -10.0F)));
        ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(raise, 28.0F, 10.0F) - tapRecoil * 5.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(raise, -10.0F, 1.5F)));
        ps.scale(0.66F, -0.66F, -0.66F);

        if (isTestTab) {
            TestTabletItemRenderer.renderTestTabletStandalone(
                    ps, buffer, light, OverlayTexture.NO_OVERLAY,
                    screenMode, screenBright, age, false);
        } else {
            DropTabletItemRenderer.renderTabletStandalone(
                    ps, buffer, light, OverlayTexture.NO_OVERLAY,
                    screenMode, screenBright, age, false);
        }
        ps.popPose();

        // --- Б. ПРАВАЯ РУКА ИГРОКА (УДЕРЖИВАЕТ ПЛАНШЕТ СПРАВА) ---
        EntityRenderer<? super AbstractClientPlayer> rawRenderer = mc.getEntityRenderDispatcher().getRenderer(player);
        if (rawRenderer instanceof PlayerRenderer playerRenderer && !player.isInvisible()) {
            ps.pushPose();
            ps.translate(
                    Mth.lerp(raise, 0.24F, 0.001F) + swayX,
                    Mth.lerp(raise, -0.44F, 0.222F) + swayY - tapRecoil * 0.015F,
                    Mth.lerp(raise, 0.68F, 0.544F) - tapRecoil * 0.030F
            );
            ps.mulPose(Axis.YP.rotationDegrees(14.0F));
            ps.mulPose(Axis.XP.rotationDegrees(4.0F));
            applyVanillaArmBase(ps, 1.0F);
            playerRenderer.renderRightHand(ps, buffer, light, player);
            ps.popPose();

            // --- В. ЛЕВАЯ РУКА ИГРОКА (ПОДНИМАЕТСЯ, НАЖИМАЕТ НА ЭКРАН И ПЛАВНО УБИРАЕТСЯ!) ---
            if (t >= 9.0F && t < LEFT_ARM_DONE_TICK) {
                float reachIn = smoothstep(Mth.clamp((t - 9.0F) / 10.0F, 0.0F, 1.0F));
                float press = (t >= 18.5F && t <= 25.5F)
                        ? Mth.sin(((t - 18.5F) / 7.0F) * (float) Math.PI)
                        : 0.0F;
                float retractOut = smoothstep(Mth.clamp((t - 25.5F) / (LEFT_ARM_DONE_TICK - 25.5F), 0.0F, 1.0F));
                float vis = reachIn * (1.0F - retractOut);

                float lx = Mth.lerp(vis, -0.735F, -0.175F) + press * 0.060F;
                float ly = Mth.lerp(vis, -0.135F,  0.495F) + press * 0.020F;
                float lz = Mth.lerp(vis,  0.724F,  0.604F) - press * 0.082F;

                ps.pushPose();
                ps.translate(lx, ly, lz);
                ps.mulPose(Axis.YP.rotationDegrees(-42.0F - press * 4.0F));
                ps.mulPose(Axis.XP.rotationDegrees(-6.0F + press * 5.0F));
                applyVanillaArmBase(ps, -1.0F);
                playerRenderer.renderLeftHand(ps, buffer, light, player);
                ps.popPose();
            }
        }
    }

    private static void applyVanillaArmBase(PoseStack ps, float sideSign) {
        ps.translate(sideSign * 0.64000005F, -0.6F, -0.71999997F);
        ps.mulPose(Axis.YP.rotationDegrees(sideSign * 45.0F));
        ps.translate(sideSign * -1.0F, 3.6F, 3.5F);
        ps.mulPose(Axis.ZP.rotationDegrees(sideSign * 120.0F));
        ps.mulPose(Axis.XP.rotationDegrees(200.0F));
        ps.mulPose(Axis.YP.rotationDegrees(sideSign * -135.0F));
        ps.translate(sideSign * 5.6F, 0.0F, 0.0F);
    }

    private static float smoothstep(float x) {
        float c = Mth.clamp(x, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }

    private static void resetState() {
        holdingTablet = false;
        lastHotbarSlot = -1;
        prevEquipTicks = 0;
        equipTicks = 0;
        playedTapSound = false;
        playedBootSound = false;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        resetState();
    }
}
