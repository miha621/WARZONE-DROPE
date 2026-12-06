package com.corvo.abilities.client;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.corvo.abilities.network.BlinkAimStateC2SPacket;
import com.corvo.abilities.network.BlinkC2SPacket;
import com.corvo.abilities.network.DoubleJumpC2SPacket;
import com.corvo.abilities.network.ModMessages;
import com.corvo.abilities.network.ToggleDarkVisionC2SPacket;
import com.corvo.abilities.network.ToggleInvisibilityC2SPacket;
import com.corvo.abilities.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CorvoAbilitiesMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientEvents {
    private static boolean canDoubleJump = false;
    private static boolean wasJumpKeyDown = false;
    private static int airTicks = 0;

    private static boolean wasBlinkKeyDown = false;
    private static boolean wasMaskZooming = false;

    private static Double savedMouseSensitivity = null;
    private static int lastAppliedZoomStep = -1;
    private static boolean shutdownHookRegistered = false;

    private static void restoreMouseSensitivity(Minecraft mc) {
        if (savedMouseSensitivity != null && mc != null && mc.options != null) {
            mc.options.sensitivity().set(savedMouseSensitivity);
            savedMouseSensitivity = null;
            lastAppliedZoomStep = -1;
        }
    }

    private static void applyZoomSensitivity(Minecraft mc, int step) {
        if (mc == null || mc.options == null) return;
        if (savedMouseSensitivity == null) {
            savedMouseSensitivity = mc.options.sensitivity().get();
            if (!shutdownHookRegistered) {
                shutdownHookRegistered = true;
                Runtime.getRuntime().addShutdownHook(new Thread(() -> restoreMouseSensitivity(Minecraft.getInstance())));
            }
        }
        int safeStep = Mth.clamp(step, 0, ClientAbilityState.MASK_ZOOM_SENSITIVITY_MULT.length - 1);
        double scaled = Mth.clamp(savedMouseSensitivity * ClientAbilityState.MASK_ZOOM_SENSITIVITY_MULT[safeStep], 0.02D, 1.0D);
        mc.options.sensitivity().set(scaled);
        lastAppliedZoomStep = safeStep;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;

        // Фаза START: двойной прыжок + удержание нулевой скорости в воздухе при прицеливании Переносом
        if (event.phase == TickEvent.Phase.START) {
            if (player == null) {
                canDoubleJump = false;
                wasJumpKeyDown = false;
                airTicks = 0;
                return;
            }

            // Мгновенно гасим падение ещё до тика физики, пока активен режим зависания
            if (ClientAbilityState.isAimHoveringNow || ClientAbilityState.isBlinkDashing()) {
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 0.0F;
            }

            boolean isJumpKeyDown = mc.options.keyJump.isDown();
            if (!ClientAbilityState.hasOutsiderMark) {
                wasJumpKeyDown = isJumpKeyDown;
                airTicks = 0;
                return;
            }

            if (player.onGround() || player.isInWater() || player.onClimbable()) {
                canDoubleJump = true;
                airTicks = 0;
            } else {
                airTicks++;
            }

            if (isJumpKeyDown && !wasJumpKeyDown && mc.screen == null) {
                if (canDoubleJump
                        && !player.onGround()
                        && airTicks >= 1
                        && !player.getAbilities().flying
                        && !player.getAbilities().mayfly
                        && !player.isInWater()
                        && !player.isFallFlying()
                        && !player.onClimbable()
                        && !player.isPassenger()) {

                    canDoubleJump = false;
                    Vec3 motion = player.getDeltaMovement();
                    player.setDeltaMovement(motion.x * 1.15, 0.58, motion.z * 1.15);
                    player.fallDistance = 0.0F;
                    player.hasImpulse = true;

                    ModMessages.sendToServer(new DoubleJumpC2SPacket());
                }
            }
            wasJumpKeyDown = isJumpKeyDown;
            return;
        }

        // Фаза END
        if (event.phase != TickEvent.Phase.END) return;

        if (player == null) {
            restoreMouseSensitivity(mc);
            return;
        }

        // 0. Окуляр маски Корво (Z)
        boolean maskZoomingNow = OutsiderMarkRenderer.isUsingMaskZoom();
        if (maskZoomingNow) {
            if (!wasMaskZooming) {
                player.playSound(ModSounds.MASK_LENS_OPEN.get(), 0.35F, 1.85F);
                player.playSound(SoundEvents.SPYGLASS_USE, 0.85F, 1.0F);
                applyZoomSensitivity(mc, ClientAbilityState.maskZoomStep);
            } else if (lastAppliedZoomStep != ClientAbilityState.maskZoomStep) {
                applyZoomSensitivity(mc, ClientAbilityState.maskZoomStep);
            }
        } else {
            if (wasMaskZooming) {
                player.playSound(ModSounds.MASK_LENS_CLOSE.get(), 0.35F, 1.75F);
                player.playSound(SoundEvents.SPYGLASS_STOP_USING, 0.85F, 1.0F);
            }
            restoreMouseSensitivity(mc);
        }
        wasMaskZooming = maskZoomingNow;

        // 1. Перенос (удержание R — зависание в воздухе + прицел; отпускание — невидимый рывок)
        boolean blinkKeyDown = ModKeyBindings.BLINK_KEY.isDown();
        if (mc.screen == null) {
            if (blinkKeyDown && !wasBlinkKeyDown) {
                if (!ClientAbilityState.hasOutsiderMark) {
                    // Скрытый режим: без Метки ничего не показываем
                } else if (ClientAbilityState.blinkCooldownTicks > 0) {
                    double sec = ClientAbilityState.blinkCooldownTicks / 20.0;
                    player.displayClientMessage(Component.literal(String.format("§7Перенос перезаряжается: %.1f сек.", sec)), true);
                } else {
                    ClientAbilityState.isAimingBlink = true;
                    ModMessages.sendToServer(new BlinkAimStateC2SPacket(true));
                    player.playSound(ModSounds.BLINK_CHARGE.get(), 0.65F, 0.90F);
                }
            } else if (!blinkKeyDown && wasBlinkKeyDown && ClientAbilityState.isAimingBlink) {
                ClientAbilityState.isAimingBlink = false;
                ModMessages.sendToServer(new BlinkAimStateC2SPacket(false));
                if (ClientAbilityState.hasOutsiderMark && ClientAbilityState.blinkCooldownTicks <= 0) {
                    ModMessages.sendToServer(new BlinkC2SPacket());
                }
            }
        } else if (ClientAbilityState.isAimingBlink) {
            ClientAbilityState.isAimingBlink = false;
            ModMessages.sendToServer(new BlinkAimStateC2SPacket(false));
        }
        wasBlinkKeyDown = blinkKeyDown;

        // Обновляем тик состояний (зависание в воздухе + плавный рывок)
        ClientAbilityState.tick(player);

        // 2. Тёмное зрение (V)
        while (ModKeyBindings.DARK_VISION_KEY.consumeClick()) {
            if (!ClientAbilityState.hasOutsiderMark) {
                continue;
            }
            ClientAbilityState.darkVisionActive = !ClientAbilityState.darkVisionActive;
            ModMessages.sendToServer(new ToggleDarkVisionC2SPacket(ClientAbilityState.darkVisionActive));
            player.displayClientMessage(
                    Component.literal(ClientAbilityState.darkVisionActive ? "§6Тёмное зрение: ВКЛ" : "§7Тёмное зрение: ВЫКЛ"),
                    true
            );
        }

        // 3. Невидимость (C)
        while (ModKeyBindings.INVISIBILITY_KEY.consumeClick()) {
            if (!ClientAbilityState.hasOutsiderMark) {
                continue;
            }
            ModMessages.sendToServer(new ToggleInvisibilityC2SPacket());
        }

        // 4. Меню превращения в мирных животных (M)
        while (ModKeyBindings.MORPH_MENU_KEY.consumeClick()) {
            if (!ClientAbilityState.hasOutsiderMark) {
                continue;
            }
            if (mc.screen == null) {
                mc.setScreen(new MorphSelectionScreen());
            }
        }
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (!OutsiderMarkRenderer.isUsingMaskZoom()) return;

        double delta = event.getScrollDelta();
        if (delta == 0.0) return;

        event.setCanceled(true);
        int oldStep = ClientAbilityState.maskZoomStep;
        int newStep = Mth.clamp(oldStep + (delta > 0 ? 1 : -1), 0, ClientAbilityState.MASK_ZOOM_FOVS.length - 1);
        if (newStep != oldStep) {
            ClientAbilityState.maskZoomStep = newStep;
            Minecraft mc = Minecraft.getInstance();
            applyZoomSensitivity(mc, newStep);
            if (mc.player != null) {
                mc.player.playSound(ModSounds.MASK_LENS_CLICK.get(), 0.45F, 1.35F + newStep * 0.2F);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        Minecraft mc = Minecraft.getInstance();
        restoreMouseSensitivity(mc);
        ClientAbilityState.clearNoGravity(mc.player);
        ClientAbilityState.reset();
        canDoubleJump = false;
        airTicks = 0;
        wasBlinkKeyDown = false;
        wasJumpKeyDown = false;
        wasMaskZooming = false;
    }
}
