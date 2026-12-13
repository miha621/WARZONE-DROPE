package com.warzone.drop.client.watch;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.client.ClientDropState;
import com.warzone.drop.client.ClientModSetup;
import com.warzone.drop.client.CutsceneAndHudHandler;
import com.warzone.drop.client.ModKeyBindings;
import com.warzone.drop.sound.ModSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Плавная 1-лицевая анимация осмотра браслета по переключателю [B] (100% совместима с TaCZ!).
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class WristwatchAnimHandler {
    private static final float ANIM_SPEED_UP = 0.115F;
    private static final float ANIM_SPEED_DOWN = 0.135F;

    private static boolean inspectOpen = false;
    private static float prevProgress = 0.0F;
    private static float progress = 0.0F;
    private static WristwatchModel cachedModel = null;

    public static boolean isInspecting() {
        return inspectOpen || progress > 0.002F;
    }

    private static boolean isHoldingTaczGun(LocalPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (main.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(main.getItem());
        return id != null && "tacz".equals(id.getNamespace());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            reset();
            return;
        }

        if (CutsceneAndHudHandler.isAnyCutsceneRunningFast()
                || ClientDropState.localDowned
                || player.isSpectator()
                || mc.screen != null) {
            inspectOpen = false;
        }

        // Автоматически убираем браслет, если игрок с оружием TaCZ начинает стрелять/прицеливаться!
        if (inspectOpen && isHoldingTaczGun(player)
                && (mc.options.keyAttack.isDown() || mc.options.keyUse.isDown())) {
            inspectOpen = false;
        }

        while (ModKeyBindings.WATCH_INSPECT_KEY.consumeClick()) {
            if (mc.screen == null && !ClientDropState.localDowned
                    && !player.isSpectator() && !CutsceneAndHudHandler.isAnyCutsceneRunningFast()) {
                inspectOpen = !inspectOpen;
                player.playSound(ModSounds.PLATE_INSERT.get(), 0.35F, inspectOpen ? 1.55F : 1.15F);
            }
        }

        prevProgress = progress;
        if (inspectOpen) {
            progress = Math.min(1.0F, progress + ANIM_SPEED_UP);
        } else {
            progress = Math.max(0.0F, progress - ANIM_SPEED_DOWN);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        if (CutsceneAndHudHandler.isAnyCutsceneRunningFast() || ClientDropState.localDowned) return;

        float pt = event.getPartialTick();
        float p = Mth.lerp(pt, prevProgress, progress);
        if (p <= 0.002F) return;

        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        if (cachedModel == null) {
            cachedModel = new WristwatchModel(mc.getEntityModels().bakeLayer(ClientModSetup.WRISTWATCH_LAYER));
        }

        float lift = smootherstep(Mth.clamp(p / 0.72F, 0.0F, 1.0F));
        float twist = smootherstep(Mth.clamp((p - 0.18F) / 0.82F, 0.0F, 1.0F));
        float settle = Mth.sin(Mth.clamp(p, 0.0F, 1.0F) * (float) Math.PI) * 0.015F;

        float age = player.tickCount + pt;
        float breathX = Mth.sin(age * 0.055F) * 0.005F * twist;
        float breathY = Mth.cos(age * 0.085F) * 0.004F * twist;

        PoseStack ps = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        int light = event.getPackedLight();

        EntityRenderer<? super AbstractClientPlayer> rawRenderer = mc.getEntityRenderDispatcher().getRenderer(player);
        ps.pushPose();
        float wx = Mth.lerp(lift, -0.58F, -0.02F) + breathX;
        float wy = Mth.lerp(lift, -0.68F, -0.09F) + breathY + settle;
        float wz = Mth.lerp(lift, -0.42F, -0.56F);

        ps.translate(wx, wy, wz);
        ps.mulPose(Axis.YP.rotationDegrees(Mth.lerp(twist, 36.0F, 5.0F)));
        ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(twist, 42.0F, -10.0F)));
        ps.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(twist, -34.0F, -3.5F)));

        // Левая рука, проходящая горизонтально через ремешок браслета
        if (rawRenderer instanceof PlayerRenderer playerRenderer && !player.isInvisible()) {
            ps.pushPose();
            ps.translate(-0.22F, -0.02F, 0.04F);
            ps.mulPose(Axis.ZP.rotationDegrees(-90.0F));
            ps.mulPose(Axis.YP.rotationDegrees(180.0F));
            ps.scale(0.68F, 0.68F, 0.68F);
            playerRenderer.renderLeftHand(ps, buffer, light, player);
            ps.popPose();
        }

        // Сам 3D тактический браслет + живой бирюзовый LCD-дисплей
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180.0F));
        float watchScale = 0.86F;
        ps.scale(watchScale, -watchScale, watchScale);
        float screenAlpha = smoothstep(Mth.clamp((p - 0.15F) / 0.55F, 0.0F, 1.0F));
        cachedModel.renderFirstPersonWithLiveScreen(ps, buffer, light, player, screenAlpha);
        ps.popPose();

        ps.popPose();
    }

    private static float smoothstep(float x) {
        float c = Mth.clamp(x, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }

    private static float smootherstep(float x) {
        float c = Mth.clamp(x, 0.0F, 1.0F);
        return c * c * c * (c * (c * 6.0F - 15.0F) + 10.0F);
    }

    private static void reset() {
        inspectOpen = false;
        prevProgress = 0.0F;
        progress = 0.0F;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }
}
