package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.data.DropManager;
import com.warzone.drop.entity.CutsceneCameraEntity;
import com.warzone.drop.entity.DropPlaneEntity;
import com.warzone.drop.entity.ModEntities;
import com.warzone.drop.network.JumpFromPlaneC2SPacket;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.ParachuteActionC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Управляет всей клиентской частью высадки Warzone:
 * 1. Фаза 0 (APPROACH): кинематографическая внешняя камера — C-130 вылетает из-за облаков,
 *    камера облетает нос и крыло с лёгкой вибрацией двигателей.
 * 2. Фаза 1 (CARGO_BAY_INTRO): плавный пролёт камеры внутри грузового отсека мимо стоящих бойцов
 *    к открывающейся задней рампе.
 * 3. Фаза 2 (DROP_OPEN): возврат управления игроку внутри самолёта + HUD маршрута + [ПРОБЕЛ] для прыжка!
 * 4. После прыжка: управляемый скайдайвинг (WASD) + раскрытие/отцепление 3D-парашюта (Пробел / Shift).
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class CutsceneAndHudHandler {
    private static CutsceneCameraEntity cameraDummy = null;
    private static int lastPhase = -1;
    private static boolean cutsceneActive = false;
    private static float targetCamYaw = 0.0F;
    private static float targetCamPitch = 0.0F;
    private static float targetCamRoll = 0.0F;

    private static boolean wasJumpDown = false;
    private static boolean wasSneakDown = false;
    private static int letterboxTicks = 0;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            restoreCamera(mc);
            return;
        }

        boolean jumpDown = mc.options.keyJump.isDown();
        boolean sneakDown = mc.options.keyShift.isDown();
        boolean jumpPressed = jumpDown && !wasJumpDown;
        boolean sneakPressed = sneakDown && !wasSneakDown;

        if (player.getVehicle() instanceof DropPlaneEntity plane) {
            int phase = plane.getPhase();
            int pTicks = plane.getPhaseTicks();

            if (phase == DropPlaneEntity.PHASE_APPROACH || phase == DropPlaneEntity.PHASE_CARGO_BAY_INTRO) {
                letterboxTicks = Math.min(12, letterboxTicks + 1);
                updateCutsceneCamera(mc, plane, phase, pTicks);
            } else {
                // Фаза DROP_OPEN: возвращаем управление игроку и поворачиваем его к открытой рампе
                letterboxTicks = Math.max(0, letterboxTicks - 1);
                if (cutsceneActive) {
                    restoreCamera(mc);
                    float rampYaw = Mth.wrapDegrees(plane.getYRot() + 180.0F);
                    player.setYRot(rampYaw);
                    player.setXRot(12.0F);
                }

                // Свободный выбор момента прыжка по нажатию ПРОБЕЛ!
                if (phase == DropPlaneEntity.PHASE_DROP_OPEN && jumpPressed && mc.screen == null) {
                    ModMessages.sendToServer(new JumpFromPlaneC2SPacket());
                }
            }
            lastPhase = phase;
        } else {
            letterboxTicks = Math.max(0, letterboxTicks - 1);
            if (cutsceneActive) {
                restoreCamera(mc);
            }
            lastPhase = -1;

            // Физика управляемого свободного падения и парашюта после прыжка
            int state = ClientDropState.getLocalState();
            if (state == DropManager.STATE_SKYDIVING || state == DropManager.STATE_PARACHUTE) {
                handleAirborneControls(mc, player, state, jumpPressed, sneakPressed);
            }
        }

        wasJumpDown = jumpDown;
        wasSneakDown = sneakDown;
    }

    private static void updateCutsceneCamera(Minecraft mc, DropPlaneEntity plane, int phase, int pTicks) {
        if (cameraDummy == null || cameraDummy.level() != mc.level) {
            cameraDummy = new CutsceneCameraEntity(ModEntities.CUTSCENE_CAMERA.get(), mc.level);
        }

        boolean phaseJustChanged = (!cutsceneActive || lastPhase != phase);
        Vec3 camPos;
        Vec3 lookTarget;

        if (phase == DropPlaneEntity.PHASE_APPROACH) {
            // Камера впереди и чуть сбоку от носа самолёта — C-130 эффектно вылетает из-за облаков!
            float t = Mth.clamp(pTicks / (float) DropPlaneEntity.APPROACH_DURATION, 0.0F, 1.0F);
            double localRight = Mth.lerp(t, 12.5, -9.5);
            double localUp = Mth.lerp(t, 0.5, 4.2);
            double localFwd = Mth.lerp(t, 26.0, 14.0);

            camPos = plane.localToWorld(localRight, localUp, localFwd);
            lookTarget = plane.localToWorld(0.0, 2.0, 2.5);
        } else {
            // Фаза 1: Камера внутри грузового отсека — скользит вдоль отряда к открывающейся задней рампе!
            float t = Mth.clamp(pTicks / (float) DropPlaneEntity.CARGO_INTRO_DURATION, 0.0F, 1.0F);
            // Мягкий плавный пролёт от передней переборки (z=+4.4) к центру прохода (z=+0.8)
            double localRight = Mth.sin(t * (float) Math.PI) * 0.25;
            double localUp = Mth.lerp(t, 2.25, 1.85);
            double localFwd = Mth.lerp(t, 4.6, 0.6);

            camPos = plane.localToWorld(localRight, localUp, localFwd);
            lookTarget = plane.localToWorld(0.0, Mth.lerp(t, 1.45, 0.85), -8.5);
        }

        if (phaseJustChanged) {
            // Мгновенная монтажная склейка без пролёта сквозь стены фюзеляжа
            cameraDummy.xo = camPos.x;
            cameraDummy.yo = camPos.y;
            cameraDummy.zo = camPos.z;
        } else {
            cameraDummy.xo = cameraDummy.getX();
            cameraDummy.yo = cameraDummy.getY();
            cameraDummy.zo = cameraDummy.getZ();
        }
        cameraDummy.setPosRaw(camPos.x, camPos.y, camPos.z);

        // Вычисляем точные углы взгляда на цель
        Vec3 diff = lookTarget.subtract(camPos);
        double horiz = Math.hypot(diff.x, diff.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-diff.x, diff.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(diff.y, Math.max(0.001, horiz)));

        // Лёгкая кинематографическая вибрация турбовинтов
        float time = plane.tickCount * 0.65F;
        float shake = (phase == DropPlaneEntity.PHASE_APPROACH) ? 0.55F : 0.35F;
        targetCamYaw = yaw + Mth.sin(time * 1.3F) * shake * 0.5F;
        targetCamPitch = pitch + Mth.cos(time * 1.7F) * shake * 0.4F;
        targetCamRoll = (phase == DropPlaneEntity.PHASE_APPROACH ? 4.5F : 0.0F) + Mth.sin(time * 1.1F) * shake;

        cameraDummy.yRotO = cameraDummy.getYRot();
        cameraDummy.xRotO = cameraDummy.getXRot();
        cameraDummy.setYRot(targetCamYaw);
        cameraDummy.setXRot(targetCamPitch);

        if (mc.getCameraEntity() != cameraDummy) {
            mc.setCameraEntity(cameraDummy);
        }
        cutsceneActive = true;
    }

    private static void restoreCamera(Minecraft mc) {
        if (mc != null && mc.player != null && mc.getCameraEntity() == cameraDummy) {
            mc.setCameraEntity(mc.player);
        }
        cutsceneActive = false;
    }

    private static void handleAirborneControls(Minecraft mc, LocalPlayer player, int state,
                                               boolean jumpPressed, boolean sneakPressed) {
        if (mc.screen == null) {
            if (state == DropManager.STATE_SKYDIVING && jumpPressed) {
                ModMessages.sendToServer(new ParachuteActionC2SPacket(true));
            } else if (state == DropManager.STATE_PARACHUTE && sneakPressed) {
                ModMessages.sendToServer(new ParachuteActionC2SPacket(false));
            }
        }

        float yawRad = (float) Math.toRadians(player.getYRot());
        Vec3 fwd = new Vec3(-Mth.sin(yawRad), 0, Mth.cos(yawRad));
        Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
        Vec3 input = fwd.scale(player.zza).add(right.scale(-player.xxa));
        if (input.lengthSqr() > 0.001) input = input.normalize();

        Vec3 vel = player.getDeltaMovement();
        if (state == DropManager.STATE_PARACHUTE) {
            // Плавный управляемый полёт на парашюте
            double speed = 0.44;
            double nx = Mth.lerp(0.18, vel.x, input.x * speed);
            double nz = Mth.lerp(0.18, vel.z, input.z * speed);
            player.setDeltaMovement(nx, -0.17, nz);
            player.fallDistance = 0.0F;
        } else {
            // Быстрый скайдайвинг с горизонтальным планированием к точке высадки
            double speed = 0.62;
            double nx = Mth.lerp(0.14, vel.x, input.x * speed);
            double nz = Mth.lerp(0.14, vel.z, input.z * speed);
            double ny = Math.max(vel.y - 0.03, -0.92);
            player.setDeltaMovement(nx, ny, nz);
            player.fallDistance = 0.0F;
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (cutsceneActive) {
            event.setYaw(targetCamYaw);
            event.setPitch(targetCamPitch);
            event.setRoll(targetCamRoll);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (cutsceneActive) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        int state = ClientDropState.getLocalState();
        if (state == DropManager.STATE_SKYDIVING) {
            event.setNewFovModifier(event.getNewFovModifier() + 0.18F);
        } else if (cutsceneActive) {
            event.setNewFovModifier(0.92F);
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();

        // Кинематографические чёрные полосы (Letterbox) во время катсцены
        if (letterboxTicks > 0) {
            int barH = (int) ((letterboxTicks / 12.0F) * (h * 0.11F));
            g.fill(0, 0, w, barH, 0xFF050709);
            g.fill(0, h - barH, w, h, 0xFF050709);
        }

        if (mc.player.getVehicle() instanceof DropPlaneEntity plane) {
            int phase = plane.getPhase();
            if (phase == DropPlaneEntity.PHASE_APPROACH || phase == DropPlaneEntity.PHASE_CARGO_BAY_INTRO) {
                int yBase = h - (int) (h * 0.11F) - 38;
                g.drawString(mc.font, "§aОПЕРАЦИЯ: §fКОРОЛЕВСКАЯ ВЫСАДКА", 18, yBase, 0xFFFFFF);
                g.drawString(mc.font, String.format("§7БОРТ: §fC-130  |  §7ВЫСОТА: §e%.0f М  |  §7СКОРОСТЬ: §e%.0f М/С",
                        plane.getY(), plane.getFlightSpeed() * 20.0F), 18, yBase + 12, 0xFFFFFF);
                String status = (phase == DropPlaneEntity.PHASE_APPROACH)
                        ? "§eВХОД В ЗОНУ ВЫСАДКИ..."
                        : "§cОТКРЫТИЕ РАМПЫ — ПРИГОТОВИТЬСЯ К ПРЫЖКУ!";
                g.drawString(mc.font, status, 18, yBase + 24, 0xFFFFFF);
            } else if (phase == DropPlaneEntity.PHASE_DROP_OPEN) {
                // Верхняя шкала траектории полёта самолёта
                int barW = 190;
                int bx = (w - barW) / 2;
                int by = 14;
                float prog = plane.getRouteProgress();
                g.fill(bx - 2, by - 2, bx + barW + 2, by + 10, 0xBB081012);
                g.renderOutline(bx - 2, by - 2, barW + 4, 12, 0xCC42E078);
                g.fill(bx, by + 3, bx + barW, by + 5, 0x88385848);
                g.fill(bx, by + 3, bx + (int) (barW * prog), by + 5, 0xFFF5D038);
                int planeMarkX = bx + (int) (barW * prog);
                g.fill(planeMarkX - 3, by, planeMarkX + 3, by + 8, 0xFF42FF78);

                g.drawCenteredString(mc.font,
                        String.format("§aЗЕЛЁНЫЙ СВЕТ  §7|  §fX: %.0f  Z: %.0f  §7|  §eY: %.0f",
                                plane.getX(), plane.getZ(), plane.getY()),
                        w / 2, by + 14, 0xFFFFFF);

                // Яркая центральная подсказка Warzone внизу экрана
                int py = h - 64;
                g.fill(w / 2 - 108, py - 4, w / 2 + 108, py + 15, 0xBB091410);
                g.renderOutline(w / 2 - 108, py - 4, 216, 19, 0xFF42E078);
                g.drawCenteredString(mc.font, "§fНажмите §a[ ПРОБЕЛ ] §fчтобы выпрыгнуть!", w / 2, py + 1, 0xFFFFFF);
            }
            return;
        }

        // HUD во время свободного падения и полёта на парашюте
        int state = ClientDropState.getLocalState();
        if (state == DropManager.STATE_SKYDIVING || state == DropManager.STATE_PARACHUTE) {
            int alt = (int) mc.player.getY();
            int cx = w / 2;
            int py = h - 68;

            if (state == DropManager.STATE_SKYDIVING) {
                // Линии скорости по краям экрана при скайдайвинге
                float t = mc.player.tickCount + event.getPartialTick();
                for (int i = 0; i < 8; i++) {
                    float ph = (t * 0.45F + i * 1.37F) % 1.0F;
                    int yPos = (int) ((i + 0.5F) * h / 8.0F);
                    int len = 14 + (int) (ph * 28);
                    int alpha = (int) ((1.0F - ph) * 110.0F);
                    int col = (alpha << 24) | 0xDDEEFF;
                    g.fill(0, yPos, len, yPos + 2, col);
                    g.fill(w - len, yPos, w, yPos + 2, col);
                }

                g.drawCenteredString(mc.font, "§eВЫСОТА: §f" + alt + " М  §7|  §eСВОБОДНОЕ ПАДЕНИЕ", cx, py - 14, 0xFFFFFF);
                g.fill(cx - 98, py - 2, cx + 98, py + 14, 0xBB0A1216);
                g.renderOutline(cx - 98, py - 2, 196, 16, 0xFFE8B838);
                g.drawCenteredString(mc.font, "§f[ §eПРОБЕЛ §f] — Открыть парашют", cx, py + 2, 0xFFFFFF);
            } else {
                g.drawCenteredString(mc.font, "§aВЫСОТА: §f" + alt + " М  §7|  §aПАРАШЮТ", cx, py - 14, 0xFFFFFF);
                g.fill(cx - 102, py - 2, cx + 102, py + 14, 0xBB0A1410);
                g.renderOutline(cx - 102, py - 2, 204, 16, 0xFF42E078);
                g.drawCenteredString(mc.font, "§f[ §eSHIFT §f] — Отцепить парашют (пикировать)", cx, py + 2, 0xFFFFFF);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        restoreCamera(Minecraft.getInstance());
        cameraDummy = null;
        lastPhase = -1;
        letterboxTicks = 0;
        ClientDropState.reset();
    }
}
