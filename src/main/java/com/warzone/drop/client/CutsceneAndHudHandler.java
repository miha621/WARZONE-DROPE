package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.data.DropManager;
import com.warzone.drop.entity.CutsceneCameraEntity;
import com.warzone.drop.entity.DropPlaneEntity;
import com.warzone.drop.entity.GasMissileEntity;
import com.warzone.drop.entity.ModEntities;
import com.warzone.drop.item.GasMaskItem;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.network.JumpFromPlaneC2SPacket;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.ParachuteActionC2SPacket;
import com.warzone.drop.network.PlacePingC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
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
 * Клиентский контроллер всех катсцен Warzone v2.0.0 и тактического HUD:
 * 1. Катсцены: Взлёт C-130 -> Пуск, падение и взрыв ракеты с выбросом зелёного газа ->
 *    Вылет C-130 из-за облаков -> Пролёт камеры в грузовом отсеке -> Зелёный свет и прыжок!
 * 2. Тактические метки (Ping на Z) — работают даже из самолёта и в полёте.
 * 3. HUD: статус Газовой зоны (стадия, таймер, множитель x2/x4/x8), рамка Противогаза и таймер фильтра,
 *    3 синих слота Бронепластин, мини-радар БПЛА и зелёная дымка газа.
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class CutsceneAndHudHandler {
    private static CutsceneCameraEntity cameraDummy = null;
    private static int lastPhase = -1;
    private static boolean cutsceneActive = false;
    private static float targetCamYaw = 0.0F;
    private static float targetCamPitch = 0.0F;
    private static float targetCamRoll = 0.0F;
    private static int missileFlashTicks = 0;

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

        ClientDropState.tickClient();
        if (missileFlashTicks > 0) missileFlashTicks--;

        // Тактическая метка (Ping на клавишу Z) — работает всегда (даже в самолёте и в полёте!)
        while (ModKeyBindings.PING_KEY.consumeClick()) {
            if (mc.screen == null) {
                HitResult hit = player.pick(260.0D, 0.0F, false);
                Vec3 pos = hit.getType() != HitResult.Type.MISS
                        ? hit.getLocation()
                        : player.getEyePosition().add(player.getLookAngle().scale(80.0));
                ModMessages.sendToServer(new PlacePingC2SPacket(pos.x, pos.y, pos.z));
            }
        }

        boolean jumpDown = mc.options.keyJump.isDown();
        boolean sneakDown = mc.options.keyShift.isDown();
        boolean jumpPressed = jumpDown && !wasJumpDown;
        boolean sneakPressed = sneakDown && !wasSneakDown;

        if (player.getVehicle() instanceof DropPlaneEntity plane) {
            int phase = plane.getPhase();
            int pTicks = plane.getPhaseTicks();

            boolean inCutscenePhase = (phase == DropPlaneEntity.PHASE_TAKEOFF
                    || phase == DropPlaneEntity.PHASE_MISSILE_CUTSCENE
                    || phase == DropPlaneEntity.PHASE_APPROACH
                    || phase == DropPlaneEntity.PHASE_CARGO_BAY_INTRO);

            if (inCutscenePhase) {
                letterboxTicks = Math.min(12, letterboxTicks + 1);
                updateCutsceneCamera(mc, plane, phase, pTicks);
            } else {
                letterboxTicks = Math.max(0, letterboxTicks - 1);
                if (cutsceneActive) {
                    restoreCamera(mc);
                    if (phase == DropPlaneEntity.PHASE_DROP_OPEN) {
                        float rampYaw = Mth.wrapDegrees(plane.getYRot() + 180.0F);
                        player.setYRot(rampYaw);
                        player.setXRot(12.0F);
                    }
                }
                if (phase == DropPlaneEntity.PHASE_DROP_OPEN && jumpPressed && mc.screen == null) {
                    ModMessages.sendToServer(new JumpFromPlaneC2SPacket());
                }
            }
            lastPhase = phase;
        } else {
            letterboxTicks = Math.max(0, letterboxTicks - 1);
            if (cutsceneActive) restoreCamera(mc);
            lastPhase = -1;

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
        float baseRoll = 0.0F;
        float shake = 0.45F;

        if (phase == DropPlaneEntity.PHASE_TAKEOFF) {
            // Камера сбоку-сзади провожает взлетающий C-130 в небо
            float t = Mth.clamp(pTicks / (float) DropPlaneEntity.TAKEOFF_DURATION, 0.0F, 1.0F);
            camPos = plane.localToWorld(Mth.lerp(t, 16.0, 21.0), Mth.lerp(t, 2.2, 6.5), Mth.lerp(t, -12.0, -22.0));
            lookTarget = plane.localToWorld(0.0, 2.5, 4.0);
            shake = 0.75F;
            baseRoll = -3.0F;
        } else if (phase == DropPlaneEntity.PHASE_MISSILE_CUTSCENE) {
            // Камера следит за пуском, падением и взрывом баллистической ракеты с выбросом зелёного газа!
            Entity mEnt = mc.level.getEntity(plane.getMissileEntityId());
            if (mEnt instanceof GasMissileEntity missile) {
                if (!missile.isExploded()) {
                    float t = Mth.clamp(missile.getAgeTicks() / (float) GasMissileEntity.FLIGHT_TICKS, 0.0F, 1.0F);
                    Vec3 mPos = missile.position();
                    camPos = mPos.add(Mth.lerp(t, 16.0, 24.0), Mth.lerp(t, 4.0, 14.0), Mth.lerp(t, 14.0, -18.0));
                    lookTarget = mPos;
                    shake = 0.85F;
                } else {
                    int post = missile.getAgeTicks() - GasMissileEntity.FLIGHT_TICKS;
                    if (post <= 2) missileFlashTicks = 14;
                    Vec3 imp = missile.getImpactPos();
                    camPos = imp.add(38.0 + post * 0.4, 24.0 + post * 0.35, 38.0);
                    lookTarget = imp.add(0.0, 6.0, 0.0);
                    shake = post < 22 ? 2.4F * (1.0F - post / 22.0F) : 0.25F;
                }
            } else {
                camPos = plane.localToWorld(14.0, 5.0, 18.0);
                lookTarget = plane.position();
            }
        } else if (phase == DropPlaneEntity.PHASE_APPROACH) {
            // Вылет C-130 из-за облаков
            float t = Mth.clamp(pTicks / (float) DropPlaneEntity.APPROACH_DURATION, 0.0F, 1.0F);
            camPos = plane.localToWorld(Mth.lerp(t, 12.5, -9.5), Mth.lerp(t, 0.5, 4.2), Mth.lerp(t, 26.0, 14.0));
            lookTarget = plane.localToWorld(0.0, 2.0, 2.5);
            baseRoll = 4.5F;
            shake = 0.55F;
        } else {
            // Внутри грузового отсека мимо отряда к открывающейся рампе
            float t = Mth.clamp(pTicks / (float) DropPlaneEntity.CARGO_INTRO_DURATION, 0.0F, 1.0F);
            camPos = plane.localToWorld(Mth.sin(t * (float) Math.PI) * 0.25, Mth.lerp(t, 2.25, 1.85), Mth.lerp(t, 4.6, 0.6));
            lookTarget = plane.localToWorld(0.0, Mth.lerp(t, 1.45, 0.85), -8.5);
            shake = 0.35F;
        }

        if (phaseJustChanged) {
            cameraDummy.xo = camPos.x; cameraDummy.yo = camPos.y; cameraDummy.zo = camPos.z;
        } else {
            cameraDummy.xo = cameraDummy.getX(); cameraDummy.yo = cameraDummy.getY(); cameraDummy.zo = cameraDummy.getZ();
        }
        cameraDummy.setPosRaw(camPos.x, camPos.y, camPos.z);

        Vec3 diff = lookTarget.subtract(camPos);
        double horiz = Math.hypot(diff.x, diff.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-diff.x, diff.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(diff.y, Math.max(0.001, horiz)));

        float time = plane.tickCount * 0.65F;
        targetCamYaw = yaw + Mth.sin(time * 1.3F) * shake * 0.5F;
        targetCamPitch = pitch + Mth.cos(time * 1.7F) * shake * 0.4F;
        targetCamRoll = baseRoll + Mth.sin(time * 1.1F) * shake;

        cameraDummy.yRotO = cameraDummy.getYRot();
        cameraDummy.xRotO = cameraDummy.getXRot();
        cameraDummy.setYRot(targetCamYaw);
        cameraDummy.setXRot(targetCamPitch);

        if (mc.getCameraEntity() != cameraDummy) mc.setCameraEntity(cameraDummy);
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
            player.setDeltaMovement(Mth.lerp(0.18, vel.x, input.x * 0.44), -0.17, Mth.lerp(0.18, vel.z, input.z * 0.44));
        } else {
            player.setDeltaMovement(Mth.lerp(0.14, vel.x, input.x * 0.62), Math.max(vel.y - 0.03, -0.92), Mth.lerp(0.14, vel.z, input.z * 0.62));
        }
        player.fallDistance = 0.0F;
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
        if (cutsceneActive) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        int state = ClientDropState.getLocalState();
        if (state == DropManager.STATE_SKYDIVING) event.setNewFovModifier(event.getNewFovModifier() + 0.18F);
        else if (cutsceneActive) event.setNewFovModifier(0.92F);
    }

    private static ItemStack findLocalGasMask(LocalPlayer p) {
        ItemStack head = p.getItemBySlot(EquipmentSlot.HEAD);
        if (head.is(ModItems.GAS_MASK.get())) return head;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(ModItems.GAS_MASK.get())) return s;
        }
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) return;

        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();

        // 1. Вспышка взрыва ракеты
        if (missileFlashTicks > 0) {
            int alpha = (int) ((missileFlashTicks / 14.0F) * 210.0F);
            g.fill(0, 0, w, h, (alpha << 24) | 0x98FF70);
        }

        // 2. Зелёная ядовитая пелена газа + оверлей Противогаза (если в газе или маска надета на голову)
        boolean inGas = ClientDropState.zoneActive
                && !(player.getVehicle() instanceof DropPlaneEntity)
                && Math.hypot(player.getX() - ClientDropState.zoneCenterX, player.getZ() - ClientDropState.zoneCenterZ) > ClientDropState.zoneCurrentRadius;
        ItemStack mask = findLocalGasMask(player);
        boolean wearingMaskHead = player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.GAS_MASK.get());
        boolean maskActiveInGas = inGas && !mask.isEmpty() && GasMaskItem.hasWorkingFilter(mask);

        if (wearingMaskHead || maskActiveInGas) {
            // Тёмная тактическая рамка очков противогаза по краям экрана
            int rim = 12;
            int col = 0xAA0A100D;
            g.fill(0, 0, w, rim, col);
            g.fill(0, h - rim, w, h, col);
            g.fill(0, rim, rim, h - rim, col);
            g.fill(w - rim, rim, w, h - rim, col);
        }

        if (inGas) {
            int gasTint = maskActiveInGas ? 0x2628A838 : 0x5824C834;
            g.fill(0, 0, w, h, gasTint);
            if (!maskActiveInGas) {
                g.drawCenteredString(mc.font, "§c⚠ ВЫ В ЯДОВИТОМ ГАЗЕ! ВЕРНИТЕСЬ В ЗОНУ!", w / 2, 42, 0xFFFFFF);
            }
        }

        // 3. Кинематографические полосы и субтитры катсцены
        if (letterboxTicks > 0) {
            int barH = (int) ((letterboxTicks / 12.0F) * (h * 0.11F));
            g.fill(0, 0, w, barH, 0xFF050709);
            g.fill(0, h - barH, w, h, 0xFF050709);
        }

        if (player.getVehicle() instanceof DropPlaneEntity plane) {
            renderPlaneHud(mc, g, plane, w, h);
            return;
        }

        // 4. ВЕРХНИЙ ЛЕВЫЙ БЛОК: Статус Газовой зоны (Стадия, Таймер, Множитель урона x2/x4/x8)
        if (ClientDropState.zoneActive) {
            int bx = 10, by = 10, bw = 152, bh = 52;
            g.fill(bx, by, bx + bw, by + bh, 0xBB08140C);
            g.renderOutline(bx, by, bw, bh, ClientDropState.zoneShrinking ? 0xFFE84238 : 0xFF38E868);

            int mult = 1 << Math.max(0, ClientDropState.zoneStage - 1);
            float dmg = ClientDropState.zoneBaseDamage * mult;
            int sec = Math.max(0, (ClientDropState.zoneTimerTicks + 19) / 20);
            String stateStr = ClientDropState.zoneShrinking ? "§cСУЖЕНИЕ!" : "§aДО СУЖЕНИЯ:";

            g.drawString(mc.font, String.format("§a☢ ЗОНА §f%d/%d  §c×%d (%.1f HP)",
                    ClientDropState.zoneStage, ClientDropState.zoneTotalStages, mult, dmg), bx + 6, by + 5, 0xFFFFFF);
            g.drawString(mc.font, String.format("%s §e%d:%02d", stateStr, sec / 60, sec % 60), bx + 6, by + 18, 0xFFFFFF);

            double distToCenter = Math.hypot(player.getX() - ClientDropState.zoneCenterX, player.getZ() - ClientDropState.zoneCenterZ);
            double distEdge = ClientDropState.zoneCurrentRadius - distToCenter;
            String edgeTxt = distEdge >= 0
                    ? String.format("§7До газа: §a%.0fм", distEdge)
                    : String.format("§cВ ГАЗЕ! До зоны: §e%.0fм", -distEdge);
            g.drawString(mc.font, edgeTxt, bx + 6, by + 31, 0xFFFFFF);
            g.drawString(mc.font, "§7[Z] — Тактическая метка", bx + 6, by + 42, 0xFFFFFF);
        }

        // 5. ПРАВЫЙ ВЕРХНИЙ БЛОК: Мини-радар БПЛА (когда БПЛА активен)
        if (ClientDropState.localUavTicks > 0) {
            renderUavMinimap(mc, g, player, w - 88, 10, 78);
        }

        // 6. ИНДИКАТОР ПРОТИВОГАЗА И ФИЛЬТРА (справа внизу)
        if (!mask.isEmpty()) {
            int ticks = GasMaskItem.getFilterTicks(mask);
            int gx = w - 122, gy = h - 36, gw = 112, gh = 26;
            g.fill(gx, gy, gx + gw, gy + gh, 0xBB0A120E);
            g.renderOutline(gx, gy, gw, gh, ticks > 0 ? 0xFF38E868 : 0xFFE83838);

            String label = ticks > 0
                    ? "§aПРОТИВОГАЗ §f" + GasMaskItem.formatTime(ticks)
                    : "§cФИЛЬТР СЛОМАН!";
            g.drawString(mc.font, label, gx + 6, gy + 4, 0xFFFFFF);

            float frac = ticks / (float) GasMaskItem.MAX_FILTER_TICKS;
            g.fill(gx + 6, gy + 16, gx + gw - 6, gy + 21, 0xFF1A241E);
            int barCol = ticks <= 0 ? 0xFFE83838 : (frac < 0.25F ? 0xFFF5A824 : 0xFF38E868);
            g.fill(gx + 6, gy + 16, gx + 6 + (int) ((gw - 12) * frac), gy + 21, barCol);
        }

        // 7. 3 СИНИХ СЛОТА БРОНЕПЛАСТИН WARZONE (над левой частью хотбара)
        if (ClientDropState.localArmorPoints > 0) {
            int startX = w / 2 - 91;
            int barY = h - 49;
            int segW = 26;
            for (int i = 0; i < 3; i++) {
                int sx = startX + i * (segW + 3);
                int segPts = Mth.clamp(ClientDropState.localArmorPoints - i * 50, 0, 50);
                g.fill(sx - 1, barY - 1, sx + segW + 1, barY + 6, 0xCC0A1420);
                g.fill(sx, barY, sx + (int) (segW * (segPts / 50.0F)), barY + 5, 0xFF32A8FF);
            }
        }

        // 8. HUD скайдайвинга / парашюта
        int state = ClientDropState.getLocalState();
        if (state == DropManager.STATE_SKYDIVING || state == DropManager.STATE_PARACHUTE) {
            int alt = (int) player.getY();
            int cx = w / 2;
            int py = h - 72;
            if (state == DropManager.STATE_SKYDIVING) {
                g.drawCenteredString(mc.font, "§eВЫСОТА: §f" + alt + " М  §7|  §eСВОБОДНОЕ ПАДЕНИЕ", cx, py - 13, 0xFFFFFF);
                g.fill(cx - 98, py - 2, cx + 98, py + 13, 0xBB0A1216);
                g.renderOutline(cx - 98, py - 2, 196, 15, 0xFFE8B838);
                g.drawCenteredString(mc.font, "§f[ §eПРОБЕЛ §f] — Открыть парашют", cx, py + 2, 0xFFFFFF);
            } else {
                g.drawCenteredString(mc.font, "§aВЫСОТА: §f" + alt + " М  §7|  §aПАРАШЮТ", cx, py - 13, 0xFFFFFF);
                g.fill(cx - 102, py - 2, cx + 102, py + 13, 0xBB0A1410);
                g.renderOutline(cx - 102, py - 2, 204, 15, 0xFF42E078);
                g.drawCenteredString(mc.font, "§f[ §eSHIFT §f] — Отцепить парашют", cx, py + 2, 0xFFFFFF);
            }
        }
    }

    private static void renderPlaneHud(Minecraft mc, GuiGraphics g, DropPlaneEntity plane, int w, int h) {
        int phase = plane.getPhase();
        int yBase = h - (int) (h * 0.11F) - 38;

        if (phase == DropPlaneEntity.PHASE_BOARDING) {
            int leftSec = Math.max(0, (plane.getBoardingMaxTicks() - plane.getPhaseTicks() + 19) / 20);
            g.drawCenteredString(mc.font, "§a[НА БОРТУ C-130] §fПогрузка отряда — взлёт через §e" + leftSec + "с", w / 2, 24, 0xFFFFFF);
        } else if (phase == DropPlaneEntity.PHASE_TAKEOFF) {
            g.drawString(mc.font, "§aЭТАП 1: §fВЗЛЁТ ТРАНСПОРТНИКА C-130", 18, yBase, 0xFFFFFF);
            g.drawString(mc.font, "§eФОРСАЖ ДВИГАТЕЛЕЙ — НАБОР ВЫСОТЫ...", 18, yBase + 14, 0xFFFFFF);
        } else if (phase == DropPlaneEntity.PHASE_MISSILE_CUTSCENE) {
            g.drawString(mc.font, "§c⚠ ВНИМАНИЕ: §fОБНАРУЖЕН ПУСК ГАЗОВОЙ РАКЕТЫ!", 18, yBase, 0xFFFFFF);
            g.drawString(mc.font, "§aВЫБРОС ЯДОВИТОГО ЗЕЛЁНОГО ГАЗА — ЗОНА АКТИВИРУЕТСЯ!", 18, yBase + 14, 0xFFFFFF);
        } else if (phase == DropPlaneEntity.PHASE_APPROACH || phase == DropPlaneEntity.PHASE_CARGO_BAY_INTRO) {
            g.drawString(mc.font, "§aОПЕРАЦИЯ: §fКОРОЛЕВСКАЯ ВЫСАДКА (WARZONE)", 18, yBase, 0xFFFFFF);
            g.drawString(mc.font, String.format("§7БОРТ: §fC-130  |  §7ВЫСОТА: §e%.0f М  |  §7СКОРОСТЬ: §e%.0f М/С",
                    plane.getY(), plane.getFlightSpeed() * 20.0F), 18, yBase + 12, 0xFFFFFF);
            g.drawString(mc.font, phase == DropPlaneEntity.PHASE_APPROACH
                    ? "§eВЫХОД ИЗ-ЗА ОБЛАКОВ..." : "§cОТКРЫТИЕ РАМПЫ — ПРИГОТОВИТЬСЯ К ПРЫЖКУ!", 18, yBase + 24, 0xFFFFFF);
        } else if (phase == DropPlaneEntity.PHASE_DROP_OPEN) {
            int barW = 190, bx = (w - barW) / 2, by = 14;
            float prog = plane.getRouteProgress();
            g.fill(bx - 2, by - 2, bx + barW + 2, by + 10, 0xBB081012);
            g.renderOutline(bx - 2, by - 2, barW + 4, 12, 0xCC42E078);
            g.fill(bx, by + 3, bx + barW, by + 5, 0x88385848);
            g.fill(bx, by + 3, bx + (int) (barW * prog), by + 5, 0xFFF5D038);
            int mx = bx + (int) (barW * prog);
            g.fill(mx - 3, by, mx + 3, by + 8, 0xFF42FF78);

            g.drawCenteredString(mc.font, String.format("§aЗЕЛЁНЫЙ СВЕТ  §7|  §fX: %.0f  Z: %.0f  §7|  §e[Z] Метка",
                    plane.getX(), plane.getZ()), w / 2, by + 14, 0xFFFFFF);

            int py = h - 64;
            g.fill(w / 2 - 108, py - 4, w / 2 + 108, py + 15, 0xBB091410);
            g.renderOutline(w / 2 - 108, py - 4, 216, 19, 0xFF42E078);
            g.drawCenteredString(mc.font, "§fНажмите §a[ ПРОБЕЛ ] §fчтобы выпрыгнуть!", w / 2, py + 1, 0xFFFFFF);
        }
    }

    private static void renderUavMinimap(Minecraft mc, GuiGraphics g, LocalPlayer player, int x, int y, int size) {
        g.fill(x, y, x + size, y + size, 0xCC06181E);
        g.renderOutline(x, y, size, size, 0xFF32D8FF);
        int cx = x + size / 2;
        int cy = y + size / 2;
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);

        // Вращающийся луч радара
        double sweepA = (player.tickCount * 0.14);
        for (int r = 4; r < size / 2 - 2; r += 3) {
            int sx = cx + (int) (Math.cos(sweepA) * r);
            int sy = cy + (int) (Math.sin(sweepA) * r);
            g.fill(sx, sy, sx + 2, sy + 2, 0x8838F0A8);
        }

        // Враги и игроки (красные точки)
        for (ClientDropState.UavContact c : ClientDropState.UAV_CONTACTS) {
            int bx = cx + (int) Mth.clamp((c.relX / 110.0F) * (size / 2 - 4), -(size / 2 - 4), size / 2 - 4);
            int by = cy + (int) Mth.clamp((c.relZ / 110.0F) * (size / 2 - 4), -(size / 2 - 4), size / 2 - 4);
            int col = c.isPlayer ? 0xFFFF2828 : 0xFFFF9628;
            g.fill(bx - 1, by - 1, bx + 2, by + 2, col);
        }

        g.drawCenteredString(mc.font, String.format("§bБПЛА %dс", (ClientDropState.localUavTicks + 19) / 20),
                cx, y + size + 3, 0xFFFFFF);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        restoreCamera(Minecraft.getInstance());
        cameraDummy = null;
        lastPhase = -1;
        letterboxTicks = 0;
        missileFlashTicks = 0;
        ClientDropState.reset();
    }
}
