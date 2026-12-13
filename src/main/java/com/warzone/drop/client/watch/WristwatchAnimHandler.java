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
 * Плавная 1-лицевая анимация осмотра тактического браслета по клавише [B] (Warzone v3.7.1):
 * - Единая жёсткая привязка «левая рука + ремешок + корпус браслета» в одной системе координат:
 *   браслет физически сидит НА запястье, а предплечье естественно выходит из-за нижнего левого края экрана!
 * - Все матрицы с положительным детерминантом (без отрицательных scale -> экран чёткий и не мерцает).
 * - 100% совместимость с TaCZ: авто-убирание при стрельбе/прицеле (ЛКМ/ПКМ) и 0 вмешательства вне осмотра.
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class WristwatchAnimHandler {
    private static final float ANIM_SPEED_UP = 0.11F;
    private static final float ANIM_SPEED_DOWN = 0.13F;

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

        // Двухфазная плавная кривая: мягкий подъём руки из-за левого нижнего края + поворот экрана к глазам
        float lift = smootherstep(Mth.clamp(p / 0.72F, 0.0F, 1.0F));
        float twist = smootherstep(Mth.clamp((p - 0.16F) / 0.84F, 0.0F, 1.0F));
        float settle = Mth.sin(Mth.clamp(p, 0.0F, 1.0F) * (float) Math.PI) * 0.012F;

        float age = player.tickCount + pt;
        float breathX = Mth.sin(age * 0.055F) * 0.004F * twist;
        float breathY = Mth.cos(age * 0.085F) * 0.003F * twist;

        PoseStack ps = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        int light = event.getPackedLight();

        // === ЕДИНАЯ СИСТЕМА КООРДИНАТ ЗАПЯСТЬЯ: (0, 0, 0) = ТОЧНЫЙ ЦЕНТР ЛЕВОГО ЗАПЯСТЬЯ! ===
        ps.pushPose();
        float wx = Mth.lerp(lift, -0.52F, -0.04F) + breathX;
        float wy = Mth.lerp(lift, -0.66F, -0.11F) + breathY + settle;
        float wz = Mth.lerp(lift, -0.34F, -0.52F);

        ps.translate(wx, wy, wz);
        // Внизу рука повёрнута вбок; поднимаясь, запястье плавно разворачивается экраном к лицу игрока!
        ps.mulPose(Axis.YP.rotationDegrees(Mth.lerp(twist, 44.0F, 7.0F)));
        ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(twist, 46.0F, -10.0F)));
        ps.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(twist, -18.0F, 13.0F)));

        // --- 1. ЛЕВАЯ РУКА ИГРОКА (плечо глубоко за левым нижним краем экрана, запястье ровно в 0,0,0!) ---
        EntityRenderer<? super AbstractClientPlayer> rawRenderer = mc.getEntityRenderDispatcher().getRenderer(player);
        if (rawRenderer instanceof PlayerRenderer playerRenderer && !player.isInvisible()) {
            boolean slim = "slim".equals(player.getModelName());
            float armCenterX = slim ? 0.34375F : 0.375F;
            float wristY = slim ? 0.55F : 0.52F;

            ps.pushPose();
            // RotZ(-90) направляет ось +Y руки (плечо -> кисть) вдоль +X (слева направо по экрану!)
            ps.mulPose(Axis.ZP.rotationDegrees(-90.0F));
            // Удлиняем предплечье к плечу (1.60x), чтобы обрез плеча НИКОГДА не попадал в кадр даже на FOV 110!
            ps.scale(1.06F, 1.60F, 1.06F);
            // Сдвигаем так, чтобы точка (armCenterX, wristY, 0) внутри renderLeftHand легла РОВНО в (0, 0, 0)!
            ps.translate(-armCenterX, -wristY, 0.0F);
            playerRenderer.renderLeftHand(ps, buffer, light, player);
            ps.popPose();
        }

        // --- 2. РЕМЕШОК БРАСЛЕТА (плотно обхватывает запястье прямо в точке 0,0,0!) ---
        ps.pushPose();
        ps.mulPose(Axis.ZP.rotationDegrees(-90.0F));
        ps.scale(1.10F, 1.16F, 1.10F);
        cachedModel.renderStrapOnly(ps, buffer, light);
        ps.popPose();

        // --- 3. КОРПУС БРАСЛЕТА + ЖИВОЙ LCD-ЭКРАН (жёстко посажен на переднюю сторону ремешка!) ---
        ps.pushPose();
        // Передняя грань руки = +0.1325, ремешка = +0.172 -> сажаем корпус в +0.158 (вплотную в ремешок, НОЛЬ зазора!)
        ps.translate(0.0F, 0.0F, 0.158F);
        // RotX(180) (det = +1!): переводит EntityModel (+X право, +Y вниз, -Z лицо) в (+X право, +Y вверх, +Z на камеру)!
        // 4 прорези справа, кнопка слева, текст читается идеально прямо!
        ps.mulPose(Axis.XP.rotationDegrees(180.0F));
        float watchScale = 0.62F;
        ps.scale(watchScale, watchScale, watchScale);

        float screenAlpha = smoothstep(Mth.clamp((p - 0.12F) / 0.50F, 0.0F, 1.0F));
        cachedModel.renderWatchUnitWithLiveScreen(ps, buffer, light, player, screenAlpha);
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
