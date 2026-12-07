package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.client.syringe.SelfReviveItemRenderer;
import com.warzone.drop.data.DropManager;
import com.warzone.drop.data.GulagManager;
import com.warzone.drop.data.TeamManager;
import com.warzone.drop.data.WarzonePlayerData;
import com.warzone.drop.entity.CutsceneCameraEntity;
import com.warzone.drop.entity.DropPlaneEntity;
import com.warzone.drop.entity.ExtractionHeliEntity;
import com.warzone.drop.entity.GasMissileEntity;
import com.warzone.drop.entity.ModEntities;
import com.warzone.drop.item.GasMaskItem;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.network.JumpFromPlaneC2SPacket;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.ParachuteActionC2SPacket;
import com.warzone.drop.network.PlacePingC2SPacket;
import com.warzone.drop.network.ReviveAllyC2SPacket;
import com.warzone.drop.network.SelfReviveC2SPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class CutsceneAndHudHandler {
    private static CutsceneCameraEntity cameraDummy = null;
    private static int lastPhase = -1;
    private static boolean cutsceneActive = false;

    private static float prevCamYaw = 0.0F, targetCamYaw = 0.0F;
    private static float prevCamPitch = 0.0F, targetCamPitch = 0.0F;
    private static float prevCamRoll = 0.0F, targetCamRoll = 0.0F;
    private static int missileFlashTicks = 0;

    private static boolean wasJumpDown = false;
    private static boolean wasSneakDown = false;
    private static boolean wasSelfReviveHeld = false;
    private static boolean wasAllyReviveHeld = false;
    private static int letterboxTicks = 0;

    private static final Map<Integer, PlaneSoundInstances.EngineRoarSound> ENGINE_SOUNDS = new HashMap<>();
    private static final Map<Integer, PlaneSoundInstances.HeliRotorSound> HELI_SOUNDS = new HashMap<>();
    private static PlaneSoundInstances.CabinHumSound activeCabinSound = null;

    // Кэшированные ссылки (обновляются 1 раз за тик — НОЛЬ переборов сущностей и инвентаря при рендере кадра!)
    private static ExtractionHeliEntity cachedActiveHeli = null;
    private static GasMissileEntity cachedExplodingMissile = null;
    private static GasMissileEntity cachedStandaloneMissile = null;

    public static boolean isGulagFirstPersonLocked() {
        int gs = ClientDropState.gulagState;
        return gs == GulagManager.GSTATE_INTRO
                || gs == GulagManager.GSTATE_COUNTDOWN
                || gs == GulagManager.GSTATE_FIGHT
                || gs == GulagManager.GSTATE_OVERTIME;
    }
    private static boolean cachedCutsceneRunning = false;
    private static ItemStack cachedLocalMask = ItemStack.EMPTY;
    private static Player cachedNearestDownedAlly = null;
    private static boolean cachedHasSyringe = false;

    public static boolean isAnyCutsceneRunningFast() { return cachedCutsceneRunning; }
    public static GasMissileEntity getCachedExplodingMissile() { return cachedExplodingMissile; }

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

        scanEntitiesAndCacheTick(mc, player);

        // Жёсткая блокировка камеры на 1-м лице во время конвоя в ГУЛАГ и всего сражения в ГУЛАГе (F5 заблокирован!)
        if (isGulagFirstPersonLocked() && mc.options.getCameraType() != CameraType.FIRST_PERSON) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }

        // Тактическая метка (Ping на Z)
        while (ModKeyBindings.PING_KEY.consumeClick()) {
            if (mc.screen == null) {
                HitResult hit = player.pick(260.0D, 0.0F, false);
                Vec3 pos = hit.getType() != HitResult.Type.MISS
                        ? hit.getLocation()
                        : player.getEyePosition().add(player.getLookAngle().scale(80.0));
                ModMessages.sendToServer(new PlacePingC2SPacket(pos.x, pos.y, pos.z));
            }
        }

        // Нокаут (отползание + удержание [R] для укола шприца в ногу) ИЛИ Поднятие союзника [F]
        if (ClientDropState.localDowned) {
            handleDownedControls(mc, player);
            if (wasAllyReviveHeld) {
                wasAllyReviveHeld = false;
                ModMessages.sendToServer(new ReviveAllyC2SPacket(false));
            }
        } else {
            if (wasSelfReviveHeld) {
                wasSelfReviveHeld = false;
                ModMessages.sendToServer(new SelfReviveC2SPacket(false));
            }
            boolean allyKey = mc.screen == null && ModKeyBindings.REVIVE_ALLY_KEY.isDown();
            if (allyKey != wasAllyReviveHeld) {
                wasAllyReviveHeld = allyKey;
                ModMessages.sendToServer(new ReviveAllyC2SPacket(allyKey));
            }
        }

        boolean jumpDown = mc.options.keyJump.isDown();
        boolean sneakDown = mc.options.keyShift.isDown();
        boolean jumpPressed = jumpDown && !wasJumpDown;
        boolean sneakPressed = sneakDown && !wasSneakDown;

        // 0. Плавная кинематографическая кат-сцена попадания в ГУЛАГ!
        if (ClientDropState.gulagState == GulagManager.GSTATE_INTRO) {
            letterboxTicks = Math.min(12, letterboxTicks + 1);
            updateGulagIntroCamera(mc, player);
            lastPhase = 200;
            wasJumpDown = jumpDown;
            wasSneakDown = sneakDown;
            return;
        }

        // 1. Проверяем активный ВЕРТОЛЁТ ПОБЕДЫ (эвакуация победителя/команды!)
        if (cachedStandaloneMissile != null && !(player.getVehicle() instanceof DropPlaneEntity)) {
            int yBase = h - (int) (h * 0.11F) - 38;
            float mAge = cachedStandaloneMissile.clientAgeSmooth;
            if (mAge < GasMissileEntity.SILO_OPEN_TICKS + 18) {
                g.drawString(mc.font, "§c⚠ ШАХТА БУНКЕРА ОТКРЫТА: §fПУСК БАЛЛИСТИЧЕСКОЙ РАКЕТЫ!", 18, yBase, 0xFFFFFF);
            } else if (!cachedStandaloneMissile.isExploded()) {
                g.drawString(mc.font, "§c⚠ РАКЕТА В ВОЗДУХЕ: §fПРИБЛИЖЕНИЕ К ЦЕЛИ!", 18, yBase, 0xFFFFFF);
            } else {
                g.drawString(mc.font, "§a☢ ВЗРЫВ ГАЗОВОЙ БОЕГОЛОВКИ!", 18, yBase, 0xFFFFFF);
            }
            return;
        }

        ExtractionHeliEntity activeHeli = cachedActiveHeli;
        if (activeHeli != null) {
            letterboxTicks = Math.min(12, letterboxTicks + 1);
            updateHeliCutsceneCamera(mc, activeHeli);
            lastPhase = 100 + activeHeli.getPhase();
            wasJumpDown = jumpDown;
            wasSneakDown = sneakDown;
            return;
        }

        // 1.5. Самостоятельная тестовая кат-сцена баллистической ракеты (с Тестового планшета!)
        GasMissileEntity standaloneMissile = cachedStandaloneMissile;
        if (standaloneMissile != null && !(player.getVehicle() instanceof DropPlaneEntity)) {
            letterboxTicks = Math.min(12, letterboxTicks + 1);
            updateStandaloneMissileCamera(mc, standaloneMissile);
            lastPhase = 300;
            wasJumpDown = jumpDown;
            wasSneakDown = sneakDown;
            return;
        }

        // 2. Самолёт высадки C-130 и бункерная ракета
        if (player.getVehicle() instanceof DropPlaneEntity plane) {
            int phase = plane.getPhase();
            float pTicks = plane.clientPhaseTicks;

            boolean inCutscenePhase = (phase == DropPlaneEntity.PHASE_TAKEOFF
                    || phase == DropPlaneEntity.PHASE_MISSILE_CUTSCENE
                    || phase == DropPlaneEntity.PHASE_APPROACH
                    || phase == DropPlaneEntity.PHASE_CARGO_BAY_INTRO);

            if (inCutscenePhase) {
                letterboxTicks = Math.min(12, letterboxTicks + 1);
                updatePlaneCutsceneCamera(mc, plane, phase, pTicks);
            } else {
                letterboxTicks = Math.max(0, letterboxTicks - 1);
                if (cutsceneActive) {
                    restoreCamera(mc);
                    if (phase == DropPlaneEntity.PHASE_DROP_OPEN) {
                        player.setYRot(Mth.wrapDegrees(plane.getYRot() + 180.0F));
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

    private static ExtractionHeliEntity findActiveExtractionHeli(Minecraft mc) {
        if (mc.level == null) return null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof ExtractionHeliEntity heli && heli.isAlive()) {
                return heli;
            }
        }
        return null;
    }

    /**
     * Возвращает true в любой кадр любой кат-сцены (взлёт, ракета из бункера, вылет C-130,
     * грузовой отсек или вертолёт победы), чтобы мгновенно скрывать руки и весь ванильный HUD/хотбар без F1!
     */
    public static boolean isAnyCutsceneRunning(Minecraft mc) {
        return cachedCutsceneRunning || cutsceneActive;
    }

    private static void scanEntitiesAndCacheTick(Minecraft mc, LocalPlayer player) {
        Iterator<Map.Entry<Integer, PlaneSoundInstances.EngineRoarSound>> it = ENGINE_SOUNDS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, PlaneSoundInstances.EngineRoarSound> e = it.next();
            if (e.getValue().isStopped() || mc.level.getEntity(e.getKey()) == null) it.remove();
        }
        Iterator<Map.Entry<Integer, PlaneSoundInstances.HeliRotorSound>> hit = HELI_SOUNDS.entrySet().iterator();
        while (hit.hasNext()) {
            Map.Entry<Integer, PlaneSoundInstances.HeliRotorSound> e = hit.next();
            if (e.getValue().isStopped() || mc.level.getEntity(e.getKey()) == null) hit.remove();
        }

        ExtractionHeliEntity foundHeli = null;
        GasMissileEntity foundExploding = null;
        GasMissileEntity foundStandalone = null;

        // ЕДИНСТВЕННЫЙ проход по сущностям за тик (вместо 30 проходов за кадр!)
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!e.isAlive()) continue;
            if (e instanceof DropPlaneEntity plane) {
                if (!ENGINE_SOUNDS.containsKey(plane.getId())) {
                    PlaneSoundInstances.EngineRoarSound s = new PlaneSoundInstances.EngineRoarSound(plane);
                    ENGINE_SOUNDS.put(plane.getId(), s);
                    mc.getSoundManager().play(s);
                }
            } else if (e instanceof ExtractionHeliEntity heli) {
                if (foundHeli == null) foundHeli = heli;
                if (!HELI_SOUNDS.containsKey(heli.getId())) {
                    PlaneSoundInstances.HeliRotorSound s = new PlaneSoundInstances.HeliRotorSound(heli);
                    HELI_SOUNDS.put(heli.getId(), s);
                    mc.getSoundManager().play(s);
                }
            } else if (e instanceof GasMissileEntity missile) {
                if (missile.isExploded()) foundExploding = missile;
                if (missile.isStandaloneCinematicCam()) foundStandalone = missile;
            }
        }

        cachedActiveHeli = foundHeli;
        cachedExplodingMissile = foundExploding;
        cachedStandaloneMissile = foundStandalone;

        if (player.getVehicle() instanceof DropPlaneEntity plane) {
            if (activeCabinSound == null || activeCabinSound.isStopped()) {
                activeCabinSound = new PlaneSoundInstances.CabinHumSound(plane);
                mc.getSoundManager().play(activeCabinSound);
            }
            int p = plane.getPhase();
            cachedCutsceneRunning = foundHeli != null || cutsceneActive
                    || p == DropPlaneEntity.PHASE_TAKEOFF
                    || p == DropPlaneEntity.PHASE_MISSILE_CUTSCENE
                    || p == DropPlaneEntity.PHASE_APPROACH
                    || p == DropPlaneEntity.PHASE_CARGO_BAY_INTRO;
        } else {
            activeCabinSound = null;
            cachedCutsceneRunning = foundHeli != null || foundStandalone != null || cutsceneActive || ClientDropState.gulagState == GulagManager.GSTATE_INTRO;
        }

        // Раз в 4 тика кэшируем противогаз, шприц и ближайшего нокнутого союзника (не сканируем инвентарь 144 раза в сек!)
        if (!cachedCutsceneRunning && player.tickCount % 4 == 0) {
            cachedLocalMask = findLocalGasMask(player);
            cachedHasSyringe = WarzonePlayerData.hasSelfReviveSyringe(player);
            cachedNearestDownedAlly = ClientDropState.localDowned ? null : findNearestDownedAlly(mc, player);
        }
    }

    private static void handleDownedControls(Minecraft mc, LocalPlayer player) {
        player.setSprinting(false);
        Vec3 vel = player.getDeltaMovement();
        boolean locked = ClientDropState.localSelfReviving || ClientDropState.localBeingRevivedByAlly;
        double maxCrawl = locked ? 0.0 : 0.085;
        double hSpd = Math.hypot(vel.x, vel.z);
        double vx = vel.x, vz = vel.z;
        if (hSpd > maxCrawl) {
            double scale = maxCrawl / hSpd;
            vx *= scale;
            vz *= scale;
        }
        player.setDeltaMovement(vx, vel.y > 0.0 ? 0.0 : vel.y, vz);

        boolean holdingKey = mc.screen == null && (
                ModKeyBindings.SELF_REVIVE_KEY.isDown()
                || (mc.options.keyUse.isDown() && (player.getMainHandItem().is(ModItems.SELF_REVIVE.get())
                        || player.getOffhandItem().is(ModItems.SELF_REVIVE.get())))
        );

        if (holdingKey != wasSelfReviveHeld) {
            wasSelfReviveHeld = holdingKey;
            ModMessages.sendToServer(new SelfReviveC2SPacket(holdingKey));
        }
    }

    private static float smoothstep(float t) {
        float c = Mth.clamp(t, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }

    private static void updateHeliCutsceneCamera(Minecraft mc, ExtractionHeliEntity heli) {
        if (cameraDummy == null || cameraDummy.level() != mc.level) {
            cameraDummy = new CutsceneCameraEntity(ModEntities.CUTSCENE_CAMERA.get(), mc.level);
        }

        int phase = heli.getPhase();
        float pTicks = heli.clientPhaseTicks;
        boolean phaseChanged = (!cutsceneActive || lastPhase != (100 + phase));
        Vec3 camPos;
        Vec3 lookTarget;
        float shake = 0.28F;

        if (phase == ExtractionHeliEntity.PHASE_APPROACH) {
            // Камера с земли провожает прилетающий сверху вертолёт эвакуации!
            Vec3 hover = heli.getHoverPos();
            float t = smoothstep(pTicks / (float) ExtractionHeliEntity.APPROACH_TICKS);
            camPos = hover.add(Mth.lerp(t, 12.0, 15.0), Mth.lerp(t, -8.5, -6.5), Mth.lerp(t, 12.0, 10.0));
            lookTarget = heli.position().add(0.0, 1.2, 0.0);
        } else if (phase == ExtractionHeliEntity.PHASE_ROPE_PICKUP) {
            // Кинематографический облёт вокруг победителя, поднимающегося по тросу в кабину!
            float t = smoothstep(pTicks / (float) ExtractionHeliEntity.PICKUP_TICKS);
            double angle = Mth.lerp(t, 0.4, 2.2);
            Vec3 hover = heli.getHoverPos();
            camPos = hover.add(Math.cos(angle) * 14.0, Mth.lerp(t, -6.5, 1.0), Math.sin(angle) * 14.0);
            lookTarget = hover.add(0.0, Mth.lerp(t, -5.5, 0.5), 0.0);
            shake = 0.42F;
        } else {
            // Отлёт вертолёта с победителями на борту в закат/облака!
            float t = smoothstep(pTicks / (float) ExtractionHeliEntity.DEPARTURE_TICKS);
            camPos = heli.localToWorld(Mth.lerp(t, 10.5, 15.0), Mth.lerp(t, 1.5, 4.5), Mth.lerp(t, -9.0, -19.0));
            lookTarget = heli.position().add(0.0, 1.0, 0.0);
            shake = 0.35F;
        }

        applySmoothCutsceneCamera(mc, camPos, lookTarget, 0.0F, shake, heli.tickCount, phaseChanged);
    }

    private static void updatePlaneCutsceneCamera(Minecraft mc, DropPlaneEntity plane, int phase, float pTicks) {
        if (cameraDummy == null || cameraDummy.level() != mc.level) {
            cameraDummy = new CutsceneCameraEntity(ModEntities.CUTSCENE_CAMERA.get(), mc.level);
        }

        boolean phaseJustChanged = (!cutsceneActive || lastPhase != phase);
        Vec3 camPos;
        Vec3 lookTarget;
        float baseRoll = 0.0F;
        float shake = 0.35F;

        if (phase == DropPlaneEntity.PHASE_TAKEOFF) {
            float t = smoothstep(pTicks / (float) DropPlaneEntity.TAKEOFF_DURATION);
            camPos = plane.localToWorld(Mth.lerp(t, 15.5, 21.5), Mth.lerp(t, 2.2, 7.2), Mth.lerp(t, -12.0, -23.0));
            lookTarget = plane.localToWorld(0.0, 2.5, 4.0);
            shake = 0.55F;
            baseRoll = -2.8F;
        } else if (phase == DropPlaneEntity.PHASE_MISSILE_CUTSCENE) {
            Entity mEnt = mc.level.getEntity(plane.getMissileEntityId());
            if (mEnt instanceof GasMissileEntity missile) {
                float mAge = missile.clientAgeSmooth;
                if (!missile.isExploded() && mAge < GasMissileEntity.SILO_OPEN_TICKS + 24.0F) {
                    Vec3 silo = missile.getLaunchPos();
                    float t = smoothstep(mAge / (GasMissileEntity.SILO_OPEN_TICKS + 24.0F));
                    camPos = silo.add(Mth.lerp(t, 15.0, 21.0), Mth.lerp(t, 5.8, 15.5), Mth.lerp(t, 15.0, 19.0));
                    Vec3 mPos = missile.samplePosition(mAge);
                    lookTarget = new Vec3(Mth.lerp(t, silo.x, mPos.x), Math.max(silo.y + 1.8, mPos.y), Mth.lerp(t, silo.z, mPos.z));
                    shake = mAge >= 22.0F ? 0.65F : 0.20F;
                } else if (!missile.isExploded()) {
                    float t = smoothstep((mAge - (GasMissileEntity.SILO_OPEN_TICKS + 24.0F))
                            / (float) (GasMissileEntity.IMPACT_TICK - (GasMissileEntity.SILO_OPEN_TICKS + 24.0F)));
                    Vec3 mPos = missile.samplePosition(mAge);
                    camPos = mPos.add(Mth.lerp(t, 20.0, 28.0), Mth.lerp(t, 8.0, 18.0), Mth.lerp(t, 16.0, -20.0));
                    lookTarget = mPos;
                    shake = 0.50F;
                } else {
                    int post = missile.getAgeTicks() - GasMissileEntity.IMPACT_TICK;
                    if (post <= 2) missileFlashTicks = 14;
                    Vec3 imp = missile.getImpactPos();
                    float st = smoothstep(post / 45.0F);
                    camPos = imp.add(Mth.lerp(st, 36.0, 58.0), Mth.lerp(st, 22.0, 40.0), Mth.lerp(st, 36.0, 58.0));
                    lookTarget = imp.add(0.0, 6.0, 0.0);
                    shake = post < 22 ? 1.85F * (1.0F - post / 22.0F) : 0.18F;
                }
            } else {
                camPos = plane.localToWorld(14.0, 5.0, 18.0);
                lookTarget = plane.position();
            }
        } else if (phase == DropPlaneEntity.PHASE_APPROACH) {
            // Плавный кинематографический пролёт камеры по широкой дуге перед носом и крылом C-130!
            float t = smoothstep(pTicks / (float) DropPlaneEntity.APPROACH_DURATION);
            double arcAngle = Mth.lerp(t, -0.58, 0.42);
            double radius = Mth.lerp(t, 29.0, 17.5);
            double localRight = Math.sin(arcAngle) * radius;
            double localFwd = Math.cos(arcAngle) * radius;
            double localUp = Mth.lerp(t, 0.6, 4.4) + Math.sin(t * Math.PI) * 1.1;
            camPos = plane.localToWorld(localRight, localUp, localFwd);
            lookTarget = plane.localToWorld(0.0, 2.1, 2.2);
            baseRoll = Mth.lerp(t, 3.8F, -2.2F);
            shake = 0.22F;
        } else {
            // Плавное скольжение камеры внутри грузового отсека вдоль строя бойцов к открывающейся рампе
            float t = smoothstep(pTicks / (float) DropPlaneEntity.CARGO_INTRO_DURATION);
            camPos = plane.localToWorld(Mth.sin(t * (float) Math.PI) * 0.18, Mth.lerp(t, 2.22, 1.82), Mth.lerp(t, 4.6, 0.55));
            lookTarget = plane.localToWorld(0.0, Mth.lerp(t, 1.45, 0.85), -8.5);
            shake = 0.16F;
        }

        applySmoothCutsceneCamera(mc, camPos, lookTarget, baseRoll, shake, plane.tickCount, phaseJustChanged);
    }

    /**
     * Кат-сцена от 1-го лица: двое вооружённых бойцов ведут вас по тюремному коридору в камеру ГУЛАГа!
     * Глаза игрока идут ровно на высоте роста (ay + 1.62) с живым покачиванием шагов, взглядами на конвоиров
     * слева/справа и толчком в камеру перед захлопыванием железных ворот!
     */
    private static void updateGulagIntroCamera(Minecraft mc, LocalPlayer player) {
        if (mc.level == null) return;
        if (cameraDummy == null || cameraDummy.level() != mc.level) {
            cameraDummy = ModEntities.CUTSCENE_CAMERA.get().create(mc.level);
        }
        if (cameraDummy == null) return;

        boolean snap = (lastPhase != 200);
        float elapsed = ClientDropState.gulagIntroElapsed;
        float prog = Mth.clamp(elapsed / (float) GulagManager.INTRO_TICKS, 0.0F, 1.0F);

        double ax = ClientDropState.gulagArenaX;
        double ay = ClientDropState.gulagArenaY;
        double az = ClientDropState.gulagArenaZ;
        double fwdZ = ClientDropState.gulagSideA ? 1.0 : -1.0;
        double leftSignX = fwdZ;

        // 0..76%: конвоиры ведут вас по коридору (z = ±24.8 -> ±14.5)
        // 76..92%: толчок через открытую железную дверь внутрь стартовой камеры (z = ±14.5 -> ±11.2)
        // 92..100%: выравнивание взгляда прямо на арену ГУЛАГа и соперника/босса!
        double zCoord;
        float bobAmp;
        float shoveTilt = 0.0F;
        if (prog < 0.76F) {
            float u = smoothstep(prog / 0.76F);
            zCoord = az - fwdZ * Mth.lerp(u, 24.8, 14.5);
            bobAmp = 1.0F;
        } else if (prog < 0.92F) {
            float u = smoothstep((prog - 0.76F) / 0.16F);
            zCoord = az - fwdZ * Mth.lerp(u, 14.5, 11.1);
            bobAmp = 0.35F;
            shoveTilt = Mth.sin(u * (float) Math.PI) * 7.5F;
        } else {
            zCoord = az - fwdZ * 11.1;
            bobAmp = 0.0F;
        }

        // Реалистичное покачивание головы при каждом шаге конвоя
        float stepBobY = Math.abs(Mth.sin(elapsed * 0.24F)) * 0.075F * bobAmp;
        float stepSwayX = Mth.cos(elapsed * 0.24F) * 0.045F * bobAmp;

        // Естественные взгляды пленника: сначала немного на левого бойца, затем на правого, затем вперёд на ворота и арену!
        float lookLatOffset = 0.0F;
        float lookPitchOffset = 0.0F;
        if (prog < 0.36F) {
            float g = Mth.sin((prog / 0.36F) * (float) Math.PI);
            lookLatOffset = (float) (leftSignX * 1.15 * g);
            lookPitchOffset = -0.15F * g;
        } else if (prog < 0.68F) {
            float g = Mth.sin(((prog - 0.36F) / 0.32F) * (float) Math.PI);
            lookLatOffset = (float) (-leftSignX * 1.10 * g);
            lookPitchOffset = -0.10F * g;
        } else if (prog < 0.88F) {
            // При толчке в камеру голова слегка клюёт вниз и возвращается на соперника
            float g = Mth.sin(((prog - 0.68F) / 0.20F) * (float) Math.PI);
            lookPitchOffset = -0.55F * g;
        }

        Vec3 camPos = new Vec3(ax + stepSwayX, ay + 1.60 + stepBobY, zCoord);
        Vec3 lookTarget = new Vec3(ax + lookLatOffset, ay + 1.52 + lookPitchOffset, zCoord + fwdZ * 4.5);

        float wakeRoll = prog < 0.18F ? (1.0F - prog / 0.18F) * 8.0F : 0.0F;
        float walkRoll = Mth.sin(elapsed * 0.24F) * 1.65F * bobAmp;
        float roll = wakeRoll + walkRoll + shoveTilt;

        applySmoothCutsceneCamera(mc, camPos, lookTarget, roll, 0.14F, player.tickCount, snap);
    }

    private static void updateStandaloneMissileCamera(Minecraft mc, GasMissileEntity missile) {
        if (cameraDummy == null || cameraDummy.level() != mc.level) {
            cameraDummy = new CutsceneCameraEntity(ModEntities.CUTSCENE_CAMERA.get(), mc.level);
        }
        boolean snap = (!cutsceneActive || lastPhase != 300);
        float mAge = missile.clientAgeSmooth;
        Vec3 camPos;
        Vec3 lookTarget;
        float shake;

        if (!missile.isExploded() && mAge < GasMissileEntity.SILO_OPEN_TICKS + 24.0F) {
            Vec3 silo = missile.getLaunchPos();
            float t = smoothstep(mAge / (GasMissileEntity.SILO_OPEN_TICKS + 24.0F));
            camPos = silo.add(Mth.lerp(t, 15.0, 21.0), Mth.lerp(t, 5.8, 15.5), Mth.lerp(t, 15.0, 19.0));
            Vec3 mPos = missile.samplePosition(mAge);
            lookTarget = new Vec3(Mth.lerp(t, silo.x, mPos.x), Math.max(silo.y + 1.8, mPos.y), Mth.lerp(t, silo.z, mPos.z));
            shake = mAge >= 22.0F ? 0.65F : 0.20F;
        } else if (!missile.isExploded()) {
            float t = smoothstep((mAge - (GasMissileEntity.SILO_OPEN_TICKS + 24.0F))
                    / (float) (GasMissileEntity.IMPACT_TICK - (GasMissileEntity.SILO_OPEN_TICKS + 24.0F)));
            Vec3 mPos = missile.samplePosition(mAge);
            camPos = mPos.add(Mth.lerp(t, 20.0, 28.0), Mth.lerp(t, 8.0, 18.0), Mth.lerp(t, 16.0, -20.0));
            lookTarget = mPos;
            shake = 0.50F;
        } else {
            int post = missile.getAgeTicks() - GasMissileEntity.IMPACT_TICK;
            if (post <= 2) missileFlashTicks = 14;
            Vec3 imp = missile.getImpactPos();
            float st = smoothstep(post / 45.0F);
            camPos = imp.add(Mth.lerp(st, 36.0, 58.0), Mth.lerp(st, 22.0, 40.0), Mth.lerp(st, 36.0, 58.0));
            lookTarget = imp.add(0.0, 6.0, 0.0);
            shake = post < 22 ? 1.85F * (1.0F - post / 22.0F) : 0.18F;
        }

        applySmoothCutsceneCamera(mc, camPos, lookTarget, 0.0F, shake, missile.tickCount, snap);
    }

    private static void applySmoothCutsceneCamera(Minecraft mc, Vec3 camPos, Vec3 lookTarget,
                                                  float baseRoll, float shake, int tickCount, boolean snap) {
        Vec3 diff = lookTarget.subtract(camPos);
        double horiz = Math.hypot(diff.x, diff.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-diff.x, diff.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(diff.y, Math.max(0.001, horiz)));

        float time = tickCount * 0.55F;
        float newYaw = yaw + Mth.sin(time * 1.2F) * shake * 0.45F;
        float newPitch = pitch + Mth.cos(time * 1.5F) * shake * 0.35F;
        float newRoll = baseRoll + Mth.sin(time * 1.0F) * shake;

        if (snap) {
            cameraDummy.xo = camPos.x; cameraDummy.yo = camPos.y; cameraDummy.zo = camPos.z;
            prevCamYaw = newYaw; prevCamPitch = newPitch; prevCamRoll = newRoll;
        } else {
            cameraDummy.xo = cameraDummy.getX(); cameraDummy.yo = cameraDummy.getY(); cameraDummy.zo = cameraDummy.getZ();
            prevCamYaw = targetCamYaw; prevCamPitch = targetCamPitch; prevCamRoll = targetCamRoll;
        }
        cameraDummy.setPosRaw(camPos.x, camPos.y, camPos.z);

        targetCamYaw = newYaw;
        targetCamPitch = newPitch;
        targetCamRoll = newRoll;

        cameraDummy.yRotO = prevCamYaw;
        cameraDummy.xRotO = prevCamPitch;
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
            if (state == DropManager.STATE_SKYDIVING && jumpPressed) ModMessages.sendToServer(new ParachuteActionC2SPacket(true));
            else if (state == DropManager.STATE_PARACHUTE && sneakPressed) ModMessages.sendToServer(new ParachuteActionC2SPacket(false));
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
        if (isGulagFirstPersonLocked()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.getCameraType() != CameraType.FIRST_PERSON) {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
        }
        if (cutsceneActive) {
            float pt = (float) event.getPartialTick();
            event.setYaw(Mth.rotLerp(pt, prevCamYaw, targetCamYaw));
            event.setPitch(Mth.lerp(pt, prevCamPitch, targetCamPitch));
            event.setRoll(Mth.lerp(pt, prevCamRoll, targetCamRoll));
        } else if (ClientDropState.localDowned) {
            event.setRoll(event.getRoll() + 7.5F);
        }
    }

    // От 1-го лица во время самореанимации рисуем 3D-шприц, который резко втыкается вниз в ногу!
    // Скрываем весь стандартный HUD (хотбар, жизни, голод, опыт, прицел, броня) во время любой кат-сцены!
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderGuiOverlayPre(RenderGuiOverlayEvent.Pre event) {
        if (isAnyCutsceneRunning(Minecraft.getInstance())) {
            event.setCanceled(true);
        }
    }

    // Полностью убираем руки и предметы от 1-го лица на весь период любой кат-сцены!
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderArm(RenderArmEvent event) {
        if (isAnyCutsceneRunning(Minecraft.getInstance())) {
            event.setCanceled(true);
        }
    }

    // Во время кат-сцены ракеты скрываем игроков, висящих в высотном самолёте ожидания
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderPlayerDuringMissile(RenderPlayerEvent.Pre event) {
        if (event.getEntity().getVehicle() instanceof DropPlaneEntity plane
                && plane.getPhase() == DropPlaneEntity.PHASE_MISSILE_CUTSCENE) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderHand(RenderHandEvent event) {
        if (isAnyCutsceneRunning(Minecraft.getInstance())) {
            event.setCanceled(true);
            return;
        }
        if (ClientDropState.localDowned && ClientDropState.localSelfReviving) {
            event.setCanceled(true);
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                float pt = event.getPartialTick();
                float cycle = Mth.clamp((ClientDropState.localReviveTicks + pt) / (float) WarzonePlayerData.SELF_REVIVE_NEEDED_TICKS, 0.0F, 1.0F);
                float jab = cycle < 0.25F ? (cycle / 0.25F) * 0.35F : (cycle < 0.42F ? Mth.lerp((cycle - 0.25F) / 0.17F, 0.35F, 1.0F) : 1.0F);
                float plunge = cycle > 0.42F ? Mth.clamp((cycle - 0.42F) / 0.55F, 0.0F, 1.0F) : 0.0F;

                PoseStack ps = event.getPoseStack();
                ps.pushPose();
                // Позиция укола вниз-вправо к ноге от 1-го лица
                ps.translate(0.24F, Mth.lerp(jab, -0.05F, -0.34F), Mth.lerp(jab, -0.62F, -0.52F));
                ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(jab, 15.0F, 32.0F)));
                ps.mulPose(Axis.ZP.rotationDegrees(18.0F));
                ps.scale(0.68F, -0.68F, -0.68F);
                SelfReviveItemRenderer.renderSyringeStandalone(
                        ps, event.getMultiBufferSource(), event.getPackedLight(),
                        OverlayTexture.NO_OVERLAY, plunge, false);
                ps.popPose();
            }
        }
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

    private static Player findNearestDownedAlly(Minecraft mc, LocalPlayer local) {
        if (mc.level == null) return null;
        Player best = null;
        double bestSq = 3.6 * 3.6;
        for (Player other : mc.level.players()) {
            if (other == local || !ClientDropState.isPlayerDowned(other.getId())) continue;
            if (!ClientDropState.canLocalRevivePlayer(other)) continue;
            double dSq = other.distanceToSqr(local);
            if (dSq <= bestSq) {
                bestSq = dSq;
                best = other;
            }
        }
        return best;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) return;

        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        float pt = event.getPartialTick();

        if (missileFlashTicks > 0) {
            int alpha = (int) ((missileFlashTicks / 14.0F) * 210.0F);
            g.fill(0, 0, w, h, (alpha << 24) | 0x98FF70);
        }

        // 1. Кинематографические полосы + Баннер ПОБЕДЫ и ЭВАКУАЦИИ ВЕРТОЛЁТОМ!
        if (letterboxTicks > 0) {
            int barH = (int) ((letterboxTicks / 12.0F) * (h * 0.11F));
            g.fill(0, 0, w, barH, 0xFF050709);
            g.fill(0, h - barH, w, h, 0xFF050709);
        }

        // 0. КИНЕМАТОГРАФИЧЕСКИЙ HUD КАТ-СЦЕНЫ ПОПАДАНИЯ В ГУЛАГ (плавный fade-in из темноты + заголовок!)
        if (ClientDropState.gulagState == GulagManager.GSTATE_INTRO) {
            float prog = Mth.clamp(ClientDropState.gulagIntroElapsed / (float) GulagManager.INTRO_TICKS, 0.0F, 1.0F);
            // Плавное пробуждение из тьмы (0..28% интро) + атмосферная виньетка
            if (prog < 0.30F) {
                int blackA = (int) ((1.0F - prog / 0.30F) * 245.0F);
                g.fill(0, 0, w, h, (blackA << 24));
            }
            int crimsonA = (int) (Mth.sin(prog * (float) Math.PI) * 38.0F);
            g.fill(0, 0, w, h, (crimsonA << 24) | 0x3A0808);

            int yBase = h - (int) (h * 0.11F) - 42;
            String header = prog < 0.75F
                    ? "§c§l⛓ КОНВОЙ — ДОБРО ПОЖАЛОВАТЬ В ГУЛАГ ⛓"
                    : "§c§l⛓ ГОТОВЬСЯ К БОЮ ЗА СВОБОДУ! ⛓";
            g.drawCenteredString(mc.font, header, w / 2, yBase, 0xFFFFFF);
            String sub = ClientDropState.gulagBossMode
                    ? "§fПобеди §cОХРАННИКА ГУЛАГА§f, чтобы вернуть свой лут и вернуться в бой!"
                    : "§fПобеди §e" + ClientDropState.gulagOpponentName + "§f, чтобы вернуть свой лут и вернуться в бой!";
            g.drawCenteredString(mc.font, sub, w / 2, yBase + 13, 0xFFFFFF);
            if (!ClientDropState.gulagWeaponLabel.isEmpty()) {
                g.drawCenteredString(mc.font, "§7ВЫДАННОЕ ОРУЖИЕ (TaCZ): §a" + ClientDropState.gulagWeaponLabel, w / 2, yBase + 26, 0xFFFFFF);
            }
            return;
        }

        // Активный боевой HUD внутри ГУЛАГа (Балкон / Отсчёт / Бой / Овертайм с флагом!)
        if (ClientDropState.gulagState != GulagManager.GSTATE_NONE) {
            renderActiveGulagHud(mc, g, w, h);
        }

        if (cachedStandaloneMissile != null && !(player.getVehicle() instanceof DropPlaneEntity)) {
            int yBase = h - (int) (h * 0.11F) - 38;
            float mAge = cachedStandaloneMissile.clientAgeSmooth;
            if (mAge < GasMissileEntity.SILO_OPEN_TICKS + 18) {
                g.drawString(mc.font, "§c⚠ ШАХТА БУНКЕРА ОТКРЫТА: §fПУСК БАЛЛИСТИЧЕСКОЙ РАКЕТЫ!", 18, yBase, 0xFFFFFF);
            } else if (!cachedStandaloneMissile.isExploded()) {
                g.drawString(mc.font, "§c⚠ РАКЕТА В ВОЗДУХЕ: §fПРИБЛИЖЕНИЕ К ЦЕЛИ!", 18, yBase, 0xFFFFFF);
            } else {
                g.drawString(mc.font, "§a☢ ВЗРЫВ ГАЗОВОЙ БОЕГОЛОВКИ!", 18, yBase, 0xFFFFFF);
            }
            return;
        }

        ExtractionHeliEntity activeHeli = cachedActiveHeli;
        if (activeHeli != null) {
            int cx = w / 2;
            int topY = (int) (h * 0.13F) + 6;
            g.fill(cx - 135, topY - 4, cx + 135, topY + 28, 0xCC0A1610);
            g.renderOutline(cx - 135, topY - 4, 270, 32, 0xFFF5C838);
            g.drawCenteredString(mc.font, "§6§l★ ПОБЕДА В КОРОЛЕВСКОЙ БИТВЕ! ★", cx, topY + 2, 0xFFFFFF);
            g.drawCenteredString(mc.font, "§aПОБЕДИТЕЛЬ: §f" + activeHeli.getWinnerLabel(), cx, topY + 15, 0xFFFFFF);

            int botY = h - (int) (h * 0.11F) - 24;
            String sub = switch (activeHeli.getPhase()) {
                case ExtractionHeliEntity.PHASE_APPROACH -> "§eВЕРТОЛЁТ ЭВАКУАЦИИ ПРИБЫВАЕТ...";
                case ExtractionHeliEntity.PHASE_ROPE_PICKUP -> "§aПОДЪЁМ ПОБЕДИТЕЛЕЙ НА БОРТ ПО ТРОСУ...";
                default -> "§bЭВАКУАЦИЯ ЗАВЕРШЕНА — УХОДИМ ИЗ ЗОНЫ!";
            };
            g.drawCenteredString(mc.font, sub, cx, botY, 0xFFFFFF);
            return;
        }

        // 2. Пелена газа + Противогаз
        float curR = ClientDropState.getInterpolatedZoneRadius(pt);
        boolean inGulagSafe = ClientDropState.isLocalPlayerInGulagSafeZone(player);
        boolean inGas = ClientDropState.zoneActive
                && !inGulagSafe
                && !(player.getVehicle() instanceof DropPlaneEntity)
                && Math.hypot(player.getX() - ClientDropState.zoneCenterX, player.getZ() - ClientDropState.zoneCenterZ) > curR;
        ItemStack mask = cachedLocalMask;
        boolean wearingMaskHead = player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.GAS_MASK.get());

        float maskCover = wearingMaskHead ? 1.0F : 0.0F;
        if (ClientDropState.gasMaskAnimTicks > 0) {
            float prog = 1.0F - (ClientDropState.gasMaskAnimTicks - pt) / (float) ClientDropState.GAS_MASK_ANIM_MAX;
            maskCover = ClientDropState.gasMaskPuttingOn ? smoothstep(prog) : (1.0F - smoothstep(prog));
        }
        if (maskCover > 0.02F) {
            int rim = Math.max(1, (int) (15 * maskCover));
            int col = ((int) (185 * maskCover) << 24) | 0x0A100D;
            g.fill(0, 0, w, rim, col);
            g.fill(0, h - rim, w, h, col);
            g.fill(0, rim, rim, h - rim, col);
            g.fill(w - rim, rim, w, h - rim, col);
        }

        if (inGas) {
            boolean protectedByMask = wearingMaskHead && GasMaskItem.hasWorkingFilter(player.getItemBySlot(EquipmentSlot.HEAD));
            g.fill(0, 0, w, h, protectedByMask ? 0x2628A838 : 0x5C24C834);
            if (!protectedByMask) {
                g.drawCenteredString(mc.font, "§c⚠ ВЫ В ЯДОВИТОМ ГАЗЕ! ВЕРНИТЕСЬ В ЗОНУ!", w / 2, 42, 0xFFFFFF);
            }
        }

        if (player.getVehicle() instanceof DropPlaneEntity plane) {
            renderPlaneHud(mc, g, plane, w, h);
            return;
        }

        // 3. HUD НОКАУТА / САМОРЕАНИМАЦИИ / ПОДНЯТИЯ СОЮЗНИКА [F]
        if (ClientDropState.localDowned) {
            int redRim = 14;
            g.fill(0, 0, w, h, 0x2A6E0808);
            g.fill(0, 0, w, redRim, 0x888E0A0A);
            g.fill(0, h - redRim, w, h, 0x888E0A0A);

            int cx = w / 2, cy = h / 2 + 24;
            int bleedSec = Math.max(0, (ClientDropState.localBleedoutTicks + 19) / 20);
            g.drawCenteredString(mc.font, "§c§lВЫ В НОКАУТЕ — ПОЛЗИТЕ В УКРЫТИЕ! §f(" + bleedSec + "с)", cx, cy, 0xFFFFFF);

            if (ClientDropState.localBeingRevivedByAlly) {
                drawReviveBar(mc, g, cx, cy + 16, ClientDropState.localReviveTicks, WarzonePlayerData.ALLY_REVIVE_NEEDED_TICKS, "§aСОЮЗНИК ПОДНИМАЕТ ВАС...");
            } else if (ClientDropState.localSelfReviving) {
                drawReviveBar(mc, g, cx, cy + 16, ClientDropState.localReviveTicks, WarzonePlayerData.SELF_REVIVE_NEEDED_TICKS, "§aУКОЛ ШПРИЦА В НОГУ...");
            } else if (cachedHasSyringe) {
                g.drawCenteredString(mc.font, "§fУдерживайте §a[ R ] §f(или ПКМ шприцом) для самореанимации!", cx, cy + 16, 0xFFFFFF);
            } else {
                g.drawCenteredString(mc.font, "§eЖдите союзника (он может поднять вас на [F])", cx, cy + 16, 0xFFFFFF);
            }
        } else if (ClientDropState.revivingAllyActive) {
            drawReviveBar(mc, g, w / 2, h / 2 + 22, ClientDropState.revivingAllyTicks,
                    WarzonePlayerData.ALLY_REVIVE_NEEDED_TICKS, "§aПОДНЯТИЕ СОЮЗНИКА: §f" + ClientDropState.revivingAllyName);
        } else {
            Player nearDowned = cachedNearestDownedAlly;
            if (nearDowned != null) {
                int cx = w / 2, cy = h / 2 + 22;
                g.fill(cx - 110, cy - 3, cx + 110, cy + 12, 0xCC091610);
                g.renderOutline(cx - 110, cy - 3, 220, 15, 0xFF42F078);
                g.drawCenteredString(mc.font, "§fУдерживайте §a[ F ] §fчтобы поднять §e" + nearDowned.getName().getString(), cx, cy + 1, 0xFFFFFF);
            }
        }

        // 4. Верхний левый угол теперь полностью чист! (БПЛА остаётся справа вверху при активации)
        if (ClientDropState.localUavTicks > 0) {
            renderUavMinimap(mc, g, player, w - 88, 10, 78);
        }

        // 5. СПИСОК СВОЕЙ КОМАНДЫ В ЛЕВОМ НИЖНЕМ УГЛУ + ЧУТЬ ВЫШЕ НЕГО ФАЗА ЗОНЫ И ДИСТАНЦИЯ В МЕТРАХ!
        int rosterTopY = renderTeamRosterBottomLeft(mc, g, player, h);
        if (ClientDropState.zoneActive) {
            renderZonePhaseAboveRoster(mc, g, player, curR, rosterTopY);
        }

        // 6. ТАБЛИЧКА КИЛЛОВ СПРАВА ПО ЦЕНТРУ КРАЯ МОНИТОРА!
        renderKillsTableRightCenter(mc, g, player, w, h);

        // 7. 3 СИНИХ СЛОТА БРОНЕПЛАСТИН (слева над броней/здоровьем)
        boolean hasVanillaArmor = player.getArmorValue() > 0;
        int platesY = hasVanillaArmor ? (h - 56) : (h - 49);
        if (ClientDropState.localArmorPoints > 0) {
            int startX = w / 2 - 91, segW = 26;
            for (int i = 0; i < 3; i++) {
                int sx = startX + i * (segW + 3);
                int segPts = Mth.clamp(ClientDropState.localArmorPoints - i * 50, 0, 50);
                g.fill(sx - 1, platesY - 1, sx + segW + 1, platesY + 5, 0xCC0A1420);
                g.fill(sx, platesY, sx + (int) (segW * (segPts / 50.0F)), platesY + 4, 0xFF32A8FF);
            }
        }

        // 8. МАЛЕНЬКАЯ ЗЕЛЁНАЯ ПОЛОСКА ПРОТИВОГАЗА ТАМ, ГДЕ ИКОНКИ ГОЛОДА (справа над хотбаром!)
        if (!mask.isEmpty() && !player.isSpectator()) {
            int ticks = GasMaskItem.getFilterTicks(mask);
            float frac = Mth.clamp(ticks / (float) GasMaskItem.MAX_FILTER_TICKS, 0.0F, 1.0F);
            int barX = w / 2 + 10; // Точно над полоской иконок голода!
            int barW = 81;
            int barH = 4;
            int barY = (player.getAirSupply() < player.getMaxAirSupply()) ? (h - 56) : (h - 47);

            g.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0xCC08120B);
            int fillCol = ticks <= 0 ? 0xFFE83838 : (frac < 0.25F ? 0xFFF5A824 : 0xFF38E868);
            int fillW = (int) (barW * frac);
            if (fillW > 0) {
                g.fill(barX, barY, barX + fillW, barY + barH, fillCol);
            } else {
                g.fill(barX, barY, barX + 6, barY + barH, 0xFFE83838);
            }
            String timeTxt = ticks > 0 ? ("§a" + GasMaskItem.formatTime(ticks)) : "§c0:00";
            g.drawString(mc.font, timeTxt, barX + barW + 4, barY - 2, 0xFFFFFF);
        }

        int state = ClientDropState.getLocalState();
        if (state == DropManager.STATE_SKYDIVING || state == DropManager.STATE_PARACHUTE) {
            int alt = (int) player.getY();
            int cx = w / 2, py = h - 72;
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

    private static void renderActiveGulagHud(Minecraft mc, GuiGraphics g, int w, int h) {
        int st = ClientDropState.gulagState;
        int sec = Math.max(0, (ClientDropState.gulagTimerTicks + 19) / 20);
        int cx = w / 2;

        if (st == GulagManager.GSTATE_BALCONY_WAIT) {
            int bw = 248, bh = 30, bx = cx - bw / 2, by = 12;
            g.fill(bx, by, bx + bw, by + bh, 0xCC120A0A);
            g.renderOutline(bx, by, bw, bh, 0xFFE8A838);
            g.drawCenteredString(mc.font, "§e⛓ БАЛКОН ГУЛАГА — " + ClientDropState.gulagOpponentName, cx, by + 5, 0xFFFFFF);
            g.drawCenteredString(mc.font, "§7Наблюдайте за ареной и кидайте камни (снежки) на [ПКМ]!", cx, by + 17, 0xFFFFFF);
            return;
        }

        int bw = 236, bh = 40, bx = cx - bw / 2, by = 10;
        int border = (st == GulagManager.GSTATE_OVERTIME) ? 0xFFF5C838 : 0xFFE84238;
        g.fill(bx, by, bx + bw, by + bh, 0xCC12080A);
        g.renderOutline(bx, by, bw, bh, border);

        String title;
        if (st == GulagManager.GSTATE_COUNTDOWN) {
            title = "§e⛓ ПРИГОТОВИТЬСЯ К БОЮ: §c§l" + Math.max(1, sec);
        } else if (st == GulagManager.GSTATE_OVERTIME) {
            title = String.format("§6§l⚑ ОВЕРТАЙМ — ЗАХВАТИ ФЛАГ! §f(%dс)", sec);
        } else {
            title = String.format("§c⛓ ГУЛАГ §7vs §f%s  §e%dс", ClientDropState.gulagOpponentName, sec);
        }
        g.drawCenteredString(mc.font, title, cx, by + 5, 0xFFFFFF);
        g.drawCenteredString(mc.font, "§a" + ClientDropState.gulagWeaponLabel, cx, by + 17, 0xFFFFFF);
        g.drawCenteredString(mc.font, "§7Победа вернёт весь ваш лут + высадку на парашюте!", cx, by + 28, 0xFFFFFF);

        // Прогресс-бар захвата флага в овертайме
        if (st == GulagManager.GSTATE_OVERTIME && ClientDropState.gulagFlagProgress > 0.01F) {
            int fw = 150, fh = 7, fx = cx - fw / 2, fy = by + bh + 6;
            g.fill(fx - 1, fy - 1, fx + fw + 1, fy + fh + 1, 0xDD141008);
            g.fill(fx, fy, fx + (int) (fw * Mth.clamp(ClientDropState.gulagFlagProgress, 0.0F, 1.0F)), fy + fh, 0xFFF5D038);
            g.renderOutline(fx - 1, fy - 1, fw + 2, fh + 2, 0xFFFFE264);
            g.drawCenteredString(mc.font, String.format("§eЗАХВАТ ФЛАГА: §f%.0f%%", ClientDropState.gulagFlagProgress * 100.0F), cx, fy + 10, 0xFFFFFF);
        }
    }

    private static int renderTeamRosterBottomLeft(Minecraft mc, GuiGraphics g, LocalPlayer local, int h) {
        int myTeam = ClientDropState.getPlayerTeam(local.getUUID());
        if (myTeam <= 0 && !ClientDropState.matchActive) return h - 10;

        List<UUID> members = new ArrayList<>();
        if (myTeam > 0) {
            members.add(local.getUUID());
            for (Map.Entry<UUID, Integer> e : ClientDropState.PLAYER_TEAMS.entrySet()) {
                if (e.getValue() == myTeam && !e.getKey().equals(local.getUUID())) {
                    members.add(e.getKey());
                }
            }
        } else {
            members.add(local.getUUID());
        }

        int rowH = 12;
        int boxW = 148;
        int boxH = 18 + members.size() * rowH;
        int bx = 10;
        int by = h - boxH - 10;

        int borderCol = (myTeam >= 1 && myTeam <= TeamManager.MAX_TEAMS)
                ? (0xFF000000 | TeamManager.TEAM_RGB[myTeam]) : 0xFF42E078;
        String tc = (myTeam >= 1 && myTeam <= TeamManager.MAX_TEAMS)
                ? TeamManager.TEAM_FORMATS[myTeam].toString() : "§a";

        g.fill(bx, by, bx + boxW, by + boxH, 0xBB081016);
        g.renderOutline(bx, by, boxW, boxH, borderCol);
        String header = myTeam > 0
                ? (tc + "★ КОМАНДА #" + myTeam + " §7(" + members.size() + "/" + ClientDropState.maxTeamSize + ")")
                : "§a★ ОТРЯД (СОЛО)";
        g.drawString(mc.font, header, bx + 5, by + 4, 0xFFFFFF);

        int ry = by + 16;
        for (UUID uid : members) {
            String name = uid.equals(local.getUUID())
                    ? local.getGameProfile().getName()
                    : ClientDropState.PLAYER_NAMES.getOrDefault(uid, "Игрок");
            if (name.length() > 11) name = name.substring(0, 11);

            boolean isSpec = ClientDropState.isEliminatedSpectator(uid);
            boolean isDowned = false;
            if (mc.level != null) {
                Player pl = mc.level.getPlayerByUUID(uid);
                if (pl != null) isDowned = ClientDropState.isPlayerDowned(pl.getId());
            }

            int lives = ClientDropState.getPlayerLives(uid);
            String status;
            if (isSpec) {
                status = "§c☠ ГУЛАГ";
            } else if (isDowned) {
                status = "§c✚ НОК";
            } else {
                status = "§c♥§f" + lives;
            }

            String nameCol = isSpec ? "§7" : (uid.equals(local.getUUID()) ? "§f" : tc);
            g.drawString(mc.font, nameCol + name, bx + 5, ry, 0xFFFFFF);
            int sw = mc.font.width(status);
            g.drawString(mc.font, status, bx + boxW - sw - 5, ry, 0xFFFFFF);
            ry += rowH;
        }
        return by;
    }

    private static void renderZonePhaseAboveRoster(Minecraft mc, GuiGraphics g, LocalPlayer player, float curR, int rosterTopY) {
        int bx = 10;
        int bw = 148;
        int bh = 36;
        int by = rosterTopY - bh - 4;

        g.fill(bx, by, bx + bw, by + bh, 0xBB08140C);
        g.renderOutline(bx, by, bw, bh, ClientDropState.zoneShrinking ? 0xFFE84238 : 0xFF38E868);

        int sec = Math.max(0, (ClientDropState.zoneTimerTicks + 19) / 20);
        String phaseTitle = String.format("§a☢ ФАЗА §f%d/%d", ClientDropState.zoneStage, ClientDropState.zoneTotalStages);
        String timerRight = ClientDropState.zoneFinished
                ? "§aСТОП"
                : String.format("%s%d:%02d", ClientDropState.zoneShrinking ? "§c" : "§e", sec / 60, sec % 60);

        g.drawString(mc.font, phaseTitle, bx + 5, by + 4, 0xFFFFFF);
        g.drawString(mc.font, timerRight, bx + bw - mc.font.width(timerRight) - 5, by + 4, 0xFFFFFF);

        double distToCenter = Math.hypot(player.getX() - ClientDropState.zoneCenterX, player.getZ() - ClientDropState.zoneCenterZ);
        double distEdge = curR - distToCenter;
        String distLine;
        if (ClientDropState.isLocalPlayerInGulagSafeZone(player)) {
            distLine = "§a⛓ В ГУЛАГЕ (защита от газа)";
        } else {
            distLine = distEdge >= 0
                    ? String.format("§7До зоны газа: §a%.0f м", distEdge)
                    : String.format("§cВ ГАЗЕ! До зоны: §e%.0f м", -distEdge);
        }
        g.drawString(mc.font, distLine, bx + 5, by + 15, 0xFFFFFF);

        double mult = Math.pow(2.0, Math.min(20, Math.max(0, ClientDropState.zoneStage - 1)));
        float dmg = (float) (ClientDropState.zoneBaseDamage * mult);
        String subLine = ClientDropState.zoneShrinking
                ? String.format("§cСужение! §7Урон: §c%.1f", dmg)
                : String.format("§7Радиус: §f%.0fм  §7Урон: §c%.1f", curR, dmg);
        g.drawString(mc.font, subLine, bx + 5, by + 25, 0xFFFFFF);
    }

    private static void renderKillsTableRightCenter(Minecraft mc, GuiGraphics g, LocalPlayer local, int w, int h) {
        boolean show = ClientDropState.matchActive || ClientDropState.zoneActive || !ClientDropState.PLAYER_KILLS.isEmpty();
        if (!show) return;

        // Собираем всех игроков с киллами (+ себя, чтобы табличка всегда показывала ваш счёт)
        Map<UUID, Integer> scoreMap = new HashMap<>(ClientDropState.PLAYER_KILLS);
        scoreMap.putIfAbsent(local.getUUID(), 0);

        List<Map.Entry<UUID, Integer>> sorted = new ArrayList<>(scoreMap.entrySet());
        sorted.sort(Comparator.comparingInt((Map.Entry<UUID, Integer> e) -> e.getValue()).reversed()
                .thenComparing(e -> e.getKey().equals(local.getUUID()) ? 0 : 1));

        int maxRows = Math.min(6, sorted.size());
        int rowH = 11;
        int boxW = 118;
        int boxH = 18 + maxRows * rowH;
        int bx = w - boxW - 6;
        int by = h / 2 - boxH / 2; // Строго справа по центру монитора!

        g.fill(bx, by, bx + boxW, by + boxH, 0xBB0A0F14);
        g.renderOutline(bx, by, boxW, boxH, 0xCCF5C838);

        int myKills = ClientDropState.getPlayerKills(local.getUUID());
        g.drawString(mc.font, "§e☠ КИЛЛЫ", bx + 5, by + 4, 0xFFFFFF);
        String myKStr = "§aВы: " + myKills;
        g.drawString(mc.font, myKStr, bx + boxW - mc.font.width(myKStr) - 5, by + 4, 0xFFFFFF);

        int ry = by + 16;
        for (int i = 0; i < maxRows; i++) {
            Map.Entry<UUID, Integer> entry = sorted.get(i);
            UUID uid = entry.getKey();
            int kills = entry.getValue();

            String name = uid.equals(local.getUUID())
                    ? local.getGameProfile().getName()
                    : ClientDropState.PLAYER_NAMES.getOrDefault(uid, "Игрок");
            if (name.length() > 11) name = name.substring(0, 11);

            int t = ClientDropState.getPlayerTeam(uid);
            String col = (t >= 1 && t <= TeamManager.MAX_TEAMS) ? TeamManager.TEAM_FORMATS[t].toString() : "§f";
            if (uid.equals(local.getUUID())) col = "§e";

            g.drawString(mc.font, col + name, bx + 5, ry, 0xFFFFFF);
            String kStr = "§f" + kills;
            g.drawString(mc.font, kStr, bx + boxW - mc.font.width(kStr) - 5, ry, 0xFFFFFF);
            ry += rowH;
        }
    }

    private static void drawReviveBar(Minecraft mc, GuiGraphics g, int cx, int by, int ticks, int maxTicks, String title) {
        int bw = 140, bh = 8, bx = cx - bw / 2;
        float frac = Mth.clamp(ticks / (float) Math.max(1, maxTicks), 0.0F, 1.0F);
        g.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xDD0A140E);
        g.fill(bx, by, bx + (int) (bw * frac), by + bh, 0xFF3CF078);
        g.renderOutline(bx - 1, by - 1, bw + 2, bh + 2, 0xFF42FF88);
        g.drawCenteredString(mc.font, String.format("%s %.0f%%", title, frac * 100.0F), cx, by + 12, 0xFFFFFF);
    }

    private static void renderPlaneHud(Minecraft mc, GuiGraphics g, DropPlaneEntity plane, int w, int h) {
        int phase = plane.getPhase();
        int yBase = h - (int) (h * 0.11F) - 38;

        if (phase == DropPlaneEntity.PHASE_BOARDING) {
            int leftSec = Math.max(0, (plane.getBoardingMaxTicks() - plane.getPhaseTicks() + 19) / 20);
            g.drawCenteredString(mc.font, "§a[НА БОРТУ C-130] §fПогрузка отряда — старт через §e" + leftSec + "с", w / 2, 24, 0xFFFFFF);
        } else if (phase == DropPlaneEntity.PHASE_MISSILE_CUTSCENE) {
            float pTicks = plane.clientPhaseTicks;
            if (pTicks < GasMissileEntity.SILO_OPEN_TICKS + 18) {
                g.drawString(mc.font, "§c⚠ ШАХТА БУНКЕРА ОТКРЫТА: §fПУСК БАЛЛИСТИЧЕСКОЙ РАКЕТЫ!", 18, yBase, 0xFFFFFF);
                g.drawString(mc.font, "§eЦЕЛЬ: НАСТРОЕННЫЙ ЦЕНТР ГАЗОВОЙ ЗОНЫ...", 18, yBase + 14, 0xFFFFFF);
            } else if (pTicks < GasMissileEntity.IMPACT_TICK) {
                g.drawString(mc.font, "§c⚠ РАКЕТА В ВОЗДУХЕ: §fПРИБЛИЖЕНИЕ К ЦЕНТРУ ЗОНЫ!", 18, yBase, 0xFFFFFF);
                g.drawString(mc.font, "§eБОРТ C-130 ВЫХОДИТ НА КУРС ВЫСАДКИ...", 18, yBase + 14, 0xFFFFFF);
            } else {
                g.drawString(mc.font, "§a☢ ВЗРЫВ В ЦЕНТРЕ ЗОНЫ — ВЫБРОС ЗЕЛЁНОГО ГАЗА!", 18, yBase, 0xFFFFFF);
                g.drawString(mc.font, "§fПЕРЕКЛЮЧЕНИЕ НА ТРАНСПОРТНИК C-130...", 18, yBase + 14, 0xFFFFFF);
            }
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
        int cx = x + size / 2, cy = y + size / 2;
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
        double sweepA = player.tickCount * 0.14;
        for (int r = 4; r < size / 2 - 2; r += 3) {
            g.fill(cx + (int) (Math.cos(sweepA) * r), cy + (int) (Math.sin(sweepA) * r),
                   cx + (int) (Math.cos(sweepA) * r) + 2, cy + (int) (Math.sin(sweepA) * r) + 2, 0x8838F0A8);
        }
        for (ClientDropState.UavContact c : ClientDropState.UAV_CONTACTS) {
            int bx = cx + (int) Mth.clamp((c.relX / 110.0F) * (size / 2 - 4), -(size / 2 - 4), size / 2 - 4);
            int by = cy + (int) Mth.clamp((c.relZ / 110.0F) * (size / 2 - 4), -(size / 2 - 4), size / 2 - 4);
            g.fill(bx - 1, by - 1, bx + 2, by + 2, c.isPlayer ? 0xFFFF2828 : 0xFFFF9628);
        }
        g.drawCenteredString(mc.font, String.format("§bБПЛА %dс", (ClientDropState.localUavTicks + 19) / 20), cx, y + size + 3, 0xFFFFFF);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        restoreCamera(Minecraft.getInstance());
        ENGINE_SOUNDS.clear();
        HELI_SOUNDS.clear();
        activeCabinSound = null;
        cameraDummy = null;
        lastPhase = -1;
        letterboxTicks = 0;
        missileFlashTicks = 0;
        wasSelfReviveHeld = false;
        wasAllyReviveHeld = false;
        cachedActiveHeli = null;
        cachedExplodingMissile = null;
        cachedStandaloneMissile = null;
        cachedCutsceneRunning = false;
        cachedLocalMask = ItemStack.EMPTY;
        cachedNearestDownedAlly = null;
        cachedHasSyringe = false;
        ClientDropState.reset();
    }
}
