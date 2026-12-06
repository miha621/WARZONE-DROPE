package com.corvo.abilities.client;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.corvo.abilities.item.ModItems;
import com.corvo.abilities.util.BlinkHelper;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Optional;

@Mod.EventBusSubscriber(modid = CorvoAbilitiesMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class OutsiderMarkRenderer {

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        AbstractClientPlayer player = mc.player;
        if (player == null) return;

        // В момент телепортации персонаж полностью невидим (скрываем и руки от первого лица)
        if (ClientAbilityState.isLocalBlinkShadow()) {
            event.setCanceled(true);
            return;
        }

        // В облике животного скрываем пустую человеческую руку от первого лица
        if (ClientAbilityState.isLocalPlayerMorphed() && event.getItemStack().isEmpty()) {
            event.setCanceled(true);
            return;
        }

        if (!ClientAbilityState.hasOutsiderMark) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        PoseStack poseStack = event.getPoseStack();
        float pt = event.getPartialTick();

        float blinkProgress = ClientAbilityState.blinkAnimTicks > 0
                ? (ClientAbilityState.blinkAnimTicks - pt) / ClientAbilityState.MAX_BLINK_ANIM_TICKS
                : 0.0F;
        blinkProgress = Mth.clamp(blinkProgress, 0.0F, 1.0F);

        float revealProgress = ClientAbilityState.markRevealTicks > 0
                ? (ClientAbilityState.markRevealTicks - pt) / ClientAbilityState.MAX_MARK_REVEAL_TICKS
                : 0.0F;
        revealProgress = Mth.clamp(revealProgress, 0.0F, 1.0F);

        float aim = ClientAbilityState.aimProgress;

        // Если в правой руке есть предмет — Метку Чужого НЕ рисуем (чтобы не мешала), оставляем только анимацию
        if (!event.getItemStack().isEmpty()) {
            applyAbilityHandAnimation(poseStack, aim, blinkProgress, revealProgress);
            return;
        }

        if (player.isInvisible() && !ClientAbilityState.isLocalPlayerInvisible()) {
            return;
        }

        // Пустая правая рука с Меткой Чужого на втором слое скина
        event.setCanceled(true);
        poseStack.pushPose();

        applyAbilityHandAnimation(poseStack, aim, blinkProgress, revealProgress);

        float swing = event.getSwingProgress();
        float equip = event.getEquipProgress();
        float f1 = Mth.sqrt(swing);
        float f2 = -0.3F * Mth.sin(f1 * (float) Math.PI);
        float f3 = 0.4F * Mth.sin(f1 * ((float) Math.PI * 2F));
        float f4 = -0.4F * Mth.sin(swing * (float) Math.PI);

        poseStack.translate(f2 + 0.64000005F, f3 - 0.6F + equip * -0.6F, f4 - 0.71999997F);
        poseStack.mulPose(Axis.YP.rotationDegrees(45.0F));
        float f5 = Mth.sin(swing * swing * (float) Math.PI);
        float f6 = Mth.sin(f1 * (float) Math.PI);
        poseStack.mulPose(Axis.YP.rotationDegrees(f6 * 70.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(f5 * -20.0F));

        poseStack.translate(-1.0F, 3.6F, 3.5F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(120.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(200.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(-135.0F));
        poseStack.translate(5.6F, 0.0F, 0.0F);

        if (!ClientAbilityState.isLocalPlayerInvisible()) {
            PlayerRenderer playerRenderer = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(player);
            MultiBufferSource bufferSource = event.getMultiBufferSource();
            playerRenderer.renderRightHand(poseStack, bufferSource, event.getPackedLight(), player);
            if (bufferSource instanceof MultiBufferSource.BufferSource bs) {
                bs.endBatch();
            }
        }

        renderTexturedMarkOnSecondSkinLayer(player, poseStack, player.tickCount + pt, aim, blinkProgress, revealProgress);

        poseStack.popPose();
    }

    private static void applyAbilityHandAnimation(PoseStack poseStack, float aim, float blink, float reveal) {
        if (reveal > 0.0F) {
            float curve = Mth.sin(reveal * (float) Math.PI);
            poseStack.translate(-0.22F * curve, 0.18F * curve, -0.15F * curve);
            poseStack.mulPose(Axis.ZP.rotationDegrees(18.0F * curve));
            poseStack.mulPose(Axis.XP.rotationDegrees(-12.0F * curve));
        }

        if (aim > 0.0F) {
            poseStack.translate(-0.14F * aim, 0.14F * aim, -0.10F * aim);
            poseStack.mulPose(Axis.XP.rotationDegrees(-16.0F * aim));
            poseStack.mulPose(Axis.YP.rotationDegrees(10.0F * aim));
        }

        if (blink > 0.0F) {
            float thrust = Mth.sin(blink * (float) Math.PI);
            poseStack.translate(-0.12F * thrust, 0.08F * thrust, -0.42F * thrust);
            poseStack.mulPose(Axis.XP.rotationDegrees(-32.0F * thrust));
        }
    }

    private static void renderTexturedMarkOnSecondSkinLayer(AbstractClientPlayer player, PoseStack poseStack,
                                                            float time, float aim, float blink, float reveal) {
        float energy = Math.max(aim * 0.90F, blink);
        boolean invisible = ClientAbilityState.isLocalPlayerInvisible();
        float pulse = 0.78F + 0.16F * Mth.sin(time * 0.14F) + 0.22F * Math.max(energy, reveal);
        pulse = Mth.clamp(pulse, 0.55F, 1.0F);

        float r = invisible ? 0.42F : Mth.lerp(energy, 1.00F, 0.30F);
        float g = invisible ? 0.82F : Mth.lerp(energy, 0.86F, 0.95F);
        float b = invisible ? 1.00F : Mth.lerp(energy, 0.52F, 1.00F);
        float alpha = (invisible ? 0.72F : Mth.clamp(0.88F + 0.12F * Math.max(energy, reveal), 0.0F, 1.0F)) * pulse;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, OutsiderMarkTexture.getLocation());

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buf = tesselator.getBuilder();
        Matrix4f m = poseStack.last().pose();

        boolean isSlim = "slim".equals(player.getModelName());
        boolean hasOuterSleeve = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
        float x;
        if (isSlim) {
            x = hasOuterSleeve ? -0.4565F : -0.4405F;
        } else {
            x = hasOuterSleeve ? -0.5190F : -0.5030F;
        }

        float cy = 0.57F;
        float cz = 0.0F;
        float s = 0.116F;

        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        buf.vertex(m, x, cy - s, cz - s).uv(0.0F, 0.0F).color(r, g, b, alpha).endVertex();
        buf.vertex(m, x, cy + s, cz - s).uv(0.0F, 1.0F).color(r, g, b, alpha).endVertex();
        buf.vertex(m, x, cy + s, cz + s).uv(1.0F, 1.0F).color(r, g, b, alpha).endVertex();
        buf.vertex(m, x, cy - s, cz + s).uv(1.0F, 0.0F).color(r, g, b, alpha).endVertex();
        tesselator.end();

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    public static boolean isUsingMaskZoom() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null
                && mc.screen == null
                && mc.options.getCameraType().isFirstPerson()
                && mc.player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.CORVO_MASK.get())
                && ModKeyBindings.MASK_ZOOM_KEY.isDown();
    }

    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        if (isUsingMaskZoom()) {
            int step = Mth.clamp(ClientAbilityState.maskZoomStep, 0, ClientAbilityState.MASK_ZOOM_FOVS.length - 1);
            event.setNewFovModifier(ClientAbilityState.MASK_ZOOM_FOVS[step]);
            return;
        }
        if (ClientAbilityState.blinkAnimTicks > 0) {
            float t = (float) ClientAbilityState.blinkAnimTicks / ClientAbilityState.MAX_BLINK_ANIM_TICKS;
            float fovBoost = Mth.sin(t * (float) Math.PI) * 0.28F;
            event.setNewFovModifier(event.getNewFovModifier() + fovBoost);
        } else if (ClientAbilityState.aimProgress > 0.0F) {
            event.setNewFovModifier(event.getNewFovModifier() - ClientAbilityState.aimProgress * 0.04F);
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        OverlayTextures.ensureRegistered();
        GuiGraphics graphics = event.getGuiGraphics();
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();

        // 1. Золотисто-дымчатый фильтр Тёмного зрения (V)
        if (ClientAbilityState.hasOutsiderMark && ClientAbilityState.darkVisionActive) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            float pulse = 0.88F + 0.12F * Mth.sin((mc.player.tickCount + event.getPartialTick()) * 0.08F);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, pulse);
            graphics.blit(OverlayTextures.DARK_VISION_VIGNETTE, 0, 0, width, height, 0.0F, 0.0F, 128, 128, 128, 128);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
        }

        // 2. Тонкая теневая рамка при Невидимости (C)
        if (ClientAbilityState.isLocalPlayerInvisible()) {
            int edge = 8;
            int shadow = 0x55081B26;
            graphics.fill(0, 0, width, edge, shadow);
            graphics.fill(0, height - edge, width, height, shadow);
            graphics.fill(0, edge, edge, height - edge, shadow);
            graphics.fill(width - edge, edge, width, height - edge, shadow);
        }

        // 3. Круглый объектив маски Корво + 3 ступени зума + дальномер
        if (isUsingMaskZoom()) {
            renderMaskLensHud(mc, graphics, width, height, event.getPartialTick());
        }

        // 4. Подсказка дистанции, режима и полоска зависания в воздухе при прицеливании Переносом (R)
        if (ClientAbilityState.hasOutsiderMark && ClientAbilityState.isAimingBlink && mc.level != null) {
            BlinkHelper.BlinkTarget target = BlinkHelper.findTarget(mc.level, mc.player);
            double blinkDist = mc.player.position().distanceTo(target.position());
            int cx = width / 2;
            int ty = height / 2 + 16;

            String info;
            if (!target.isSafe()) {
                info = "§cТочка заблокирована";
            } else if (target.passedThroughGrate()) {
                info = String.format("§bСквозь решётку: §f%.1f м", blinkDist);
            } else if (target.isLedgeVault()) {
                info = String.format("§6На блок/уступ: §f%.1f м", blinkDist);
            } else {
                info = String.format("§bПеренос: §f%.1f м", blinkDist);
            }
            graphics.drawCenteredString(mc.font, info, cx, ty, 0xFFFFFF);

            if (ClientAbilityState.isAimHoveringNow) {
                int barW = 50;
                int barH = 3;
                int bx = cx - barW / 2;
                int by = ty + 12;
                float leftFrac = Mth.clamp(
                        1.0F - (float) ClientAbilityState.aimHoverTicks / (float) ClientAbilityState.MAX_AIM_HOVER_TICKS,
                        0.0F, 1.0F
                );
                graphics.fill(bx - 1, by - 1, bx + barW + 1, by + barH + 1, 0xAA081018);
                graphics.fill(bx, by, bx + (int) (barW * leftFrac), by + barH, 0xEE58D8FF);
            }
        } else if (ClientAbilityState.hasOutsiderMark && ClientAbilityState.blinkCooldownTicks > 0) {
            int cx = width / 2;
            int barW = 54;
            int barH = 4;
            int bx = cx - barW / 2;
            int by = height / 2 + 16;

            float remaining = (float) ClientAbilityState.blinkCooldownTicks / (float) ClientAbilityState.blinkMaxCooldownTicks;
            float readyFrac = Mth.clamp(1.0F - remaining, 0.0F, 1.0F);

            graphics.fill(bx - 1, by - 1, bx + barW + 1, by + barH + 1, 0xCC0A0E14);
            graphics.fill(bx, by, bx + (int) (barW * readyFrac), by + barH, 0xEE3CE6FF);
            graphics.renderOutline(bx - 1, by - 1, barW + 2, barH + 2, 0xAAC89B42);

            String cdText = String.format("§b%.1fс", ClientAbilityState.blinkCooldownTicks / 20.0);
            graphics.drawCenteredString(mc.font, cdText, cx, by + 7, 0xFFFFFF);
        }

        // 5. Лёгкая сине-теневая вспышка в момент невидимой телепортации (Blink) или получения Метки
        if (ClientAbilityState.isLocalBlinkShadow()) {
            int edgeX = width / 12;
            int edgeY = height / 12;
            int veil = 0x7A061828;
            graphics.fill(0, 0, width, height, 0x3805121E);
            graphics.fill(0, 0, width, edgeY, veil);
            graphics.fill(0, height - edgeY, width, height, veil);
            graphics.fill(0, edgeY, edgeX, height - edgeY, veil);
            graphics.fill(width - edgeX, edgeY, width, height - edgeY, veil);
        } else if (ClientAbilityState.blinkAnimTicks > 0) {
            float t = (float) ClientAbilityState.blinkAnimTicks / ClientAbilityState.MAX_BLINK_ANIM_TICKS;
            int alpha = (int) (Mth.sin(t * (float) Math.PI) * 65.0F);
            int color = (alpha << 24) | 0x0A2A48;
            graphics.fill(0, 0, width, height, color);
        } else if (ClientAbilityState.markRevealTicks > 30) {
            float t = (ClientAbilityState.markRevealTicks - 30) / 20.0F;
            int alpha = (int) (Mth.sin(t * (float) Math.PI) * 85.0F);
            int color = (alpha << 24) | 0xE6B84D;
            graphics.fill(0, 0, width, height, color);
        }
    }

    private record RangefinderResult(double distance, String targetName, boolean isEntity) {}

    private static RangefinderResult measureTargetDistance(Minecraft mc, float pt, double maxRange) {
        if (mc.player == null || mc.level == null) {
            return new RangefinderResult(-1.0, null, false);
        }

        Vec3 eyePos = mc.player.getEyePosition(pt);
        Vec3 lookVec = mc.player.getViewVector(pt);

        HitResult blockHit = mc.player.pick(maxRange, pt, false);
        double bestDist = maxRange;
        boolean hasBlock = blockHit.getType() != HitResult.Type.MISS;
        if (hasBlock) {
            bestDist = eyePos.distanceTo(blockHit.getLocation());
        }

        Vec3 entitySearchEnd = eyePos.add(lookVec.scale(bestDist));
        AABB searchBox = mc.player.getBoundingBox().expandTowards(lookVec.scale(bestDist)).inflate(1.5D);
        List<Entity> candidates = mc.level.getEntities(mc.player, searchBox,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator());

        LivingEntity closestEntity = null;
        double closestEntityDist = bestDist;

        for (Entity candidate : candidates) {
            AABB box = candidate.getBoundingBox().inflate(0.22D);
            Optional<Vec3> hitOpt = box.clip(eyePos, entitySearchEnd);
            if (hitOpt.isPresent()) {
                double d = eyePos.distanceTo(hitOpt.get());
                if (d < closestEntityDist) {
                    closestEntityDist = d;
                    closestEntity = (LivingEntity) candidate;
                }
            }
        }

        if (closestEntity != null) {
            return new RangefinderResult(closestEntityDist, closestEntity.getDisplayName().getString(), true);
        }
        if (hasBlock) {
            return new RangefinderResult(bestDist, null, false);
        }
        return new RangefinderResult(-1.0, null, false);
    }

    private static void renderMaskLensHud(Minecraft mc, GuiGraphics graphics, int width, int height, float pt) {
        int lensSize = Math.min(width, height);
        int left = (width - lensSize) / 2;
        int top = (height - lensSize) / 2;

        int dark = 0xF507090D;
        if (left > 0) {
            graphics.fill(0, 0, left, height, dark);
            graphics.fill(left + lensSize, 0, width, height, dark);
        }
        if (top > 0) {
            graphics.fill(left, 0, left + lensSize, top, dark);
            graphics.fill(left, top + lensSize, left + lensSize, height, dark);
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(OverlayTextures.MASK_LENS_APERTURE, left, top, lensSize, lensSize, 0.0F, 0.0F, 256, 256, 256, 256);
        RenderSystem.disableBlend();

        int cx = width / 2;
        int cy = height / 2;
        int brass = 0xC8D2A44A;
        graphics.fill(cx - 26, cy, cx - 7, cy + 1, brass);
        graphics.fill(cx + 8, cy, cx + 27, cy + 1, brass);
        graphics.fill(cx, cy - 26, cx + 1, cy - 7, brass);
        graphics.fill(cx, cy + 8, cx + 1, cy + 27, brass);

        for (int off = 14; off <= 22; off += 8) {
            graphics.fill(cx - off, cy - 2, cx - off + 1, cy + 3, brass);
            graphics.fill(cx + off, cy - 2, cx + off + 1, cy + 3, brass);
        }

        RangefinderResult rf = measureTargetDistance(mc, pt, 200.0D);

        if (rf.distance() >= 0.0) {
            String quickDist = (rf.isEntity() ? "§c" : "§e") + String.format("%.1f м", rf.distance());
            graphics.drawString(mc.font, quickDist, cx + 32, cy - 4, 0xFFFFFF);
        } else {
            graphics.drawString(mc.font, "§7>200 м", cx + 32, cy - 4, 0xFFFFFF);
        }

        int step = Mth.clamp(ClientAbilityState.maskZoomStep, 0, ClientAbilityState.MASK_ZOOM_LABELS.length - 1);
        String zoomLabel = "§6ОКУЛЯР " + ClientAbilityState.MASK_ZOOM_LABELS[step] + " §7(Колёсико)";
        graphics.drawCenteredString(mc.font, zoomLabel, cx, top + lensSize - 48, 0xFFFFFF);

        if (rf.distance() >= 0.0) {
            String targetInfo;
            if (rf.isEntity() && rf.targetName() != null) {
                targetInfo = String.format("§cЦель: §f%s §7| §e%.1f м", rf.targetName(), rf.distance());
            } else {
                String blinkTag = rf.distance() <= BlinkHelper.MAX_DISTANCE ? " §b[В зоне Переноса]" : "";
                targetInfo = String.format("§eРасстояние: §f%.1f м%s", rf.distance(), blinkTag);
            }
            graphics.drawCenteredString(mc.font, targetInfo, cx, top + lensSize - 34, 0xFFFFFF);
        } else {
            graphics.drawCenteredString(mc.font, "§7Расстояние до цели: >200 м", cx, top + lensSize - 34, 0xFFFFFF);
        }
    }
}
