package com.corvo.abilities.client;

import com.corvo.abilities.data.CorvoData;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class ClientAbilityState {
    public static final int MAX_BLINK_ANIM_TICKS = 10;
    public static final int MAX_MARK_REVEAL_TICKS = 50;
    public static final int MAX_AIM_HOVER_TICKS = CorvoData.MAX_AIM_HOVER_TICKS;

    // 3 ступени зума линзы маски Корво и множители чувствительности мыши
    public static final float[] MASK_ZOOM_FOVS = {0.52F, 0.28F, 0.13F};
    public static final String[] MASK_ZOOM_LABELS = {"2.0x", "3.5x", "6.0x"};
    public static final double[] MASK_ZOOM_SENSITIVITY_MULT = {0.58D, 0.38D, 0.22D};

    public static boolean hasOutsiderMark = false;
    public static boolean darkVisionActive = false;
    public static boolean isAimingBlink = false;

    public static int blinkAnimTicks = 0;
    public static int markRevealTicks = 0;
    public static float aimProgress = 0.0F;

    public static int blinkCooldownTicks = 0;
    public static int blinkMaxCooldownTicks = 30;

    public static Vec3 blinkDashStart = null;
    public static Vec3 blinkDashTarget = null;
    public static int blinkDashTotalTicks = 0;
    public static int blinkDashCurrentTick = 0;

    // Зависание в воздухе при прицеливании Переносом (удержание R)
    public static int aimHoverTicks = 0;
    public static boolean isAimHoveringNow = false;
    private static boolean clientAppliedNoGravity = false;

    // Невидимость игроков во время телепортации (entityId -> оставшиеся тики)
    private static final Map<Integer, Integer> BLINK_SHADOW_TICKS = new HashMap<>();

    public static int maskZoomStep = 1;

    public static void handleMarkSync(int playerId, boolean hasMark, boolean playRevealAnim) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            Entity entity = mc.level.getEntity(playerId);
            if (entity instanceof Player player) {
                player.getPersistentData().putBoolean(CorvoData.MARK_KEY, hasMark);
            }
        }
        if (mc.player != null && mc.player.getId() == playerId) {
            hasOutsiderMark = hasMark;
            mc.player.getPersistentData().putBoolean(CorvoData.MARK_KEY, hasMark);
            if (!hasMark) {
                darkVisionActive = false;
                isAimingBlink = false;
            }
            if (playRevealAnim && hasMark) {
                markRevealTicks = MAX_MARK_REVEAL_TICKS;
            }
        }
    }

    public static void handleBlinkShadowSync(int playerId, int shadowTicks) {
        if (shadowTicks <= 0) {
            BLINK_SHADOW_TICKS.remove(playerId);
        } else {
            BLINK_SHADOW_TICKS.put(playerId, shadowTicks);
        }
    }

    public static boolean isBlinkShadow(int playerId) {
        return BLINK_SHADOW_TICKS.getOrDefault(playerId, 0) > 0;
    }

    public static boolean isLocalBlinkShadow() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        return isBlinkDashing() || isBlinkShadow(mc.player.getId());
    }

    public static void handleInvisibilitySync(int playerId, boolean invisible) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(playerId);
        if (entity instanceof Player player) {
            player.getPersistentData().putBoolean(CorvoData.INVIS_KEY, invisible);
        }
    }

    public static void handleMorphSync(int playerId, String entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(playerId);
        if (entity instanceof Player player) {
            player.getPersistentData().putString(CorvoData.MORPH_KEY, entityId == null ? "" : entityId);
            MorphAndInvisibilityRenderer.invalidateCache(player.getUUID());
            player.refreshDimensions();
        }
    }

    public static boolean isLocalPlayerInvisible() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && CorvoData.isInvisible(mc.player);
    }

    public static boolean isLocalPlayerMorphed() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        String id = CorvoData.getMorphId(mc.player);
        return id != null && !id.isEmpty();
    }

    public static void triggerBlinkDash(Vec3 start, Vec3 target, int dashTicks, int cooldownTicks) {
        blinkAnimTicks = MAX_BLINK_ANIM_TICKS;
        blinkDashStart = start;
        blinkDashTarget = target;
        blinkDashTotalTicks = Math.max(1, dashTicks);
        blinkDashCurrentTick = 0;
        blinkMaxCooldownTicks = Math.max(1, cooldownTicks);
        blinkCooldownTicks = cooldownTicks;
        aimHoverTicks = 0; // Обновляем запас зависания после каждого телепорта

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            BLINK_SHADOW_TICKS.put(mc.player.getId(), blinkDashTotalTicks + 1);
        }
    }

    public static boolean isBlinkDashing() {
        return blinkDashStart != null && blinkDashTarget != null && blinkDashCurrentTick < blinkDashTotalTicks;
    }

    public static void tick(Player localPlayer) {
        if (blinkAnimTicks > 0) {
            blinkAnimTicks--;
        }
        if (markRevealTicks > 0) {
            markRevealTicks--;
        }
        if (blinkCooldownTicks > 0) {
            blinkCooldownTicks--;
        }
        if (isAimingBlink) {
            aimProgress = Math.min(1.0F, aimProgress + 0.25F);
        } else {
            aimProgress = Math.max(0.0F, aimProgress - 0.25F);
        }

        // Отсчёт невидимости игроков во время телепорта
        if (!BLINK_SHADOW_TICKS.isEmpty()) {
            Iterator<Map.Entry<Integer, Integer>> it = BLINK_SHADOW_TICKS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<Integer, Integer> entry = it.next();
                int next = entry.getValue() - 1;
                if (next <= 0) {
                    it.remove();
                } else {
                    entry.setValue(next);
                }
            }
        }

        isAimHoveringNow = false;

        if (localPlayer == null) return;

        // 1. Плавный пролёт игрока и камеры к точке Переноса (без гравитации)
        if (isBlinkDashing()) {
            blinkDashCurrentTick++;
            float linearT = (float) blinkDashCurrentTick / (float) blinkDashTotalTicks;
            float easedT = 1.0F - (1.0F - linearT) * (1.0F - linearT);
            Vec3 nextPos = blinkDashStart.lerp(blinkDashTarget, easedT);
            localPlayer.setNoGravity(true);
            clientAppliedNoGravity = true;
            localPlayer.setPos(nextPos.x, nextPos.y, nextPos.z);
            localPlayer.setDeltaMovement(Vec3.ZERO);
            localPlayer.fallDistance = 0.0F;

            if (blinkDashCurrentTick >= blinkDashTotalTicks) {
                blinkDashStart = null;
                blinkDashTarget = null;
                BLINK_SHADOW_TICKS.remove(localPlayer.getId());
                localPlayer.setNoGravity(false);
                clientAppliedNoGravity = false;
            }
            return;
        }

        // 2. Зависание в воздухе при прицеливании Переносом (R в воздухе)
        boolean grounded = localPlayer.onGround() || localPlayer.isInWater() || localPlayer.onClimbable();
        if (grounded) {
            aimHoverTicks = 0;
            if (clientAppliedNoGravity) {
                localPlayer.setNoGravity(false);
                clientAppliedNoGravity = false;
            }
        } else if (isAimingBlink
                && !localPlayer.getAbilities().flying
                && !localPlayer.isPassenger()
                && !localPlayer.isFallFlying()
                && aimHoverTicks < MAX_AIM_HOVER_TICKS) {
            aimHoverTicks++;
            isAimHoveringNow = true;
            clientAppliedNoGravity = true;
            localPlayer.setNoGravity(true);
            localPlayer.setDeltaMovement(Vec3.ZERO);
            localPlayer.fallDistance = 0.0F;
        } else if (clientAppliedNoGravity) {
            localPlayer.setNoGravity(false);
            clientAppliedNoGravity = false;
        }
    }

    public static void clearNoGravity(Player localPlayer) {
        if (localPlayer != null && clientAppliedNoGravity) {
            localPlayer.setNoGravity(false);
        }
        clientAppliedNoGravity = false;
        isAimHoveringNow = false;
    }

    public static void reset() {
        hasOutsiderMark = false;
        darkVisionActive = false;
        isAimingBlink = false;
        blinkAnimTicks = 0;
        markRevealTicks = 0;
        aimProgress = 0.0F;
        blinkCooldownTicks = 0;
        blinkDashStart = null;
        blinkDashTarget = null;
        blinkDashCurrentTick = 0;
        blinkDashTotalTicks = 0;
        aimHoverTicks = 0;
        isAimHoveringNow = false;
        clientAppliedNoGravity = false;
        maskZoomStep = 1;
        BLINK_SHADOW_TICKS.clear();
        MorphAndInvisibilityRenderer.clearAllCache();
    }
}
