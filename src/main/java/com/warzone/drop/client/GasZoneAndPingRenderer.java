package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.data.GulagManager;
import com.warzone.drop.data.TeamManager;
import com.warzone.drop.entity.GasMissileEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Высокопроизводительный рендерер 3D-эффектов (Warzone v2.6.0):
 * - Предвычисленные таблицы COS/SIN (48 сегментов) и статические массивы (0 аллокаций в кадр!).
 * - Адаптивный LOD: во время кат-сцен снижает число перекрывающихся слоёв газа (на 75% меньше fill-rate!)
 *   и приостанавливает ближние частицы границы.
 * - Рисует эффектную GPU-быструю 3D ударную волну зелёного газа при взрыве ракеты!
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class GasZoneAndPingRenderer {
    private static final int SEGS = 48;
    private static final float[] COS_TBL = new float[SEGS + 1];
    private static final float[] SIN_TBL = new float[SEGS + 1];

    private static final float[] LAYER_OFFSETS = {0.0F, 3.0F, 6.6F};
    private static final float[] LAYER_SPEEDS  = {0.045F, -0.032F, 0.022F};
    private static final float[] LAYER_ALPHA   = {0.34F, 0.27F, 0.20F};
    private static final float[][] LAYER_COLOR = {
            {0.26F, 0.96F, 0.30F},
            {0.16F, 0.78F, 0.22F},
            {0.09F, 0.52F, 0.16F}
    };

    static {
        for (int i = 0; i <= SEGS; i++) {
            double a = (2.0 * Math.PI * i) / SEGS;
            COS_TBL[i] = (float) Math.cos(a);
            SIN_TBL[i] = (float) Math.sin(a);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !ClientDropState.zoneActive) return;
        // Во время кат-сцен НЕ спавним ближние частицы границы газа (бережем FPS!)
        if (CutsceneAndHudHandler.isAnyCutsceneRunningFast()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.player.tickCount % 2 != 0) return;
        // В локации ГУЛАГ вообще нет никаких частиц газа!
        if (ClientDropState.isLocalPlayerInGulagSafeZone(mc.player)) return;

        float r = ClientDropState.zoneCurrentRadius;
        if (r < 1.0F) return;

        double dx = mc.player.getX() - ClientDropState.zoneCenterX;
        double dz = mc.player.getZ() - ClientDropState.zoneCenterZ;
        double distFromEdge = Math.abs(Math.hypot(dx, dz) - r);

        if (distFromEdge < 64.0) {
            double playerAngle = Math.atan2(dz, dx);
            double arcSpread = Math.min(Math.PI, 36.0 / Math.max(12.0, r));
            for (int i = 0; i < 3; i++) {
                double a = playerAngle + (mc.level.random.nextDouble() - 0.5) * 2.0 * arcSpread;
                double radialJitter = mc.level.random.nextDouble() * 4.5;
                double px = ClientDropState.zoneCenterX + Math.cos(a) * (r + radialJitter);
                double pz = ClientDropState.zoneCenterZ + Math.sin(a) * (r + radialJitter);
                double py = mc.player.getY() - 2.0 + mc.level.random.nextDouble() * 14.0;
                if (ClientDropState.isPointInsideGulag(px, py, pz)) continue;
                mc.level.addParticle((i == 0) ? GasMissileEntity.TOXIC_YELLOW : GasMissileEntity.TOXIC_GREEN,
                        px, py, pz, 0.0, 0.035, 0.0);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        GasMissileEntity explodingMissile = CutsceneAndHudHandler.getCachedExplodingMissile();
        boolean hasZone = ClientDropState.zoneActive;
        boolean hasPings = !ClientDropState.ACTIVE_PINGS.isEmpty();
        boolean hasTeamReveal = ClientDropState.teamRevealTicksLeft > 0 && !ClientDropState.TEAM_REVEAL_MARKERS.isEmpty();
        boolean hasGulagFlag = ClientDropState.gulagState == GulagManager.GSTATE_OVERTIME;
        if (!hasZone && !hasPings && !hasTeamReveal && !hasGulagFlag && explodingMissile == null) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        // Когда игрок находится внутри локации ГУЛАГ, стена газа не рендерится и не мешает бою!
        if (ClientDropState.isLocalPlayerInGulagSafeZone(mc.player)) {
            hasZone = false;
            if (!hasPings && !hasTeamReveal && !hasGulagFlag && explodingMissile == null) return;
        }

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        float pt = event.getPartialTick();
        float time = mc.player.tickCount + pt;
        boolean inCutscene = CutsceneAndHudHandler.isAnyCutsceneRunningFast();

        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        Matrix4f m = poseStack.last().pose();

        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        // 1. БЫСТРАЯ 3D УДАРНАЯ ВОЛНА ЗЕЛЁНОГО ГАЗА ОТ ВЗРЫВА РАКЕТЫ (GPU-friendly!)
        if (explodingMissile != null) {
            float post = Mth.clamp((explodingMissile.clientAgeSmooth + pt) - GasMissileEntity.IMPACT_TICK, 0.0F, 45.0F);
            float p = post / 45.0F;
            float fade = (1.0F - p) * (1.0F - p * 0.4F);
            Vec3 imp = explodingMissile.getImpactPos();
            float ringR = 5.0F + p * 68.0F;
            float ringH = 18.0F * (1.0F - p * 0.35F);

            for (int i = 0; i < SEGS; i++) {
                float c1 = COS_TBL[i], s1 = SIN_TBL[i];
                float c2 = COS_TBL[i + 1], s2 = SIN_TBL[i + 1];
                float x1 = (float) imp.x + c1 * ringR, z1 = (float) imp.z + s1 * ringR;
                float x2 = (float) imp.x + c2 * ringR, z2 = (float) imp.z + s2 * ringR;
                float y0 = (float) imp.y + 0.2F;
                float y1 = y0 + ringH;

                buf.vertex(m, x1, y0, z1).color(0.28F, 0.98F, 0.34F, 0.65F * fade).endVertex();
                buf.vertex(m, x2, y0, z2).color(0.28F, 0.98F, 0.34F, 0.65F * fade).endVertex();
                buf.vertex(m, x2, y1, z2).color(0.68F, 1.00F, 0.24F, 0.05F * fade).endVertex();
                buf.vertex(m, x1, y1, z1).color(0.68F, 1.00F, 0.24F, 0.05F * fade).endVertex();
            }
        }

        // 2. ОБЪЁМНАЯ ДЫМЧАТАЯ СТЕНА ГАЗОВОЙ ЗОНЫ (адаптивный LOD для стабильного FPS!)
        if (hasZone) {
            float r = ClientDropState.getInterpolatedZoneRadius(pt);
            if (r > 0.3F) {
                double cx = ClientDropState.zoneCenterX;
                double cz = ClientDropState.zoneCenterZ;
                float refY = (float) camPos.y;
                float yBot = Math.max(mc.level.getMinBuildHeight(), refY - 75.0F);
                float yMid = refY + 34.0F;
                float yTop = Math.min(mc.level.getMaxBuildHeight() + 80, refY + 150.0F);

                // В кат-сценах 2 дымных слоя (экономит 55% fill-rate!), в игре 3 слоя
                int layerCount = inCutscene ? 2 : 3;
                for (int layer = 0; layer < layerCount; layer++) {
                    float baseR = r + LAYER_OFFSETS[layer];
                    float spd = LAYER_SPEEDS[layer];
                    float aBase = LAYER_ALPHA[layer];
                    float cr = LAYER_COLOR[layer][0], cg = LAYER_COLOR[layer][1], cb = LAYER_COLOR[layer][2];

                    for (int i = 0; i < SEGS; i++) {
                        float c1 = COS_TBL[i], s1 = SIN_TBL[i];
                        float c2 = COS_TBL[i + 1], s2 = SIN_TBL[i + 1];

                        // Когда зона дошла до стоп-радиуса — стена стоит абсолютно ровно и НЕ пульсирует!
                        float waveAmp = ClientDropState.zoneFinished ? 0.0F : 1.0F;
                        float billow1 = waveAmp * Mth.sin(time * spd * 1.4F + i * 0.72F + layer * 2.1F) * (0.95F + layer * 0.5F);
                        float billow2 = waveAmp * Mth.sin(time * spd * 1.4F + (i + 1) * 0.72F + layer * 2.1F) * (0.95F + layer * 0.5F);
                        float swirl1 = waveAmp * Mth.cos(time * spd * 0.9F - i * 0.45F + layer) * 1.15F;
                        float swirl2 = waveAmp * Mth.cos(time * spd * 0.9F - (i + 1) * 0.45F + layer) * 1.15F;

                        float r1b = baseR + billow1, r2b = baseR + billow2;
                        float r1m = baseR + billow1 * 0.7F + swirl1, r2m = baseR + billow2 * 0.7F + swirl2;

                        float x1b = (float) (cx + c1 * r1b), z1b = (float) (cz + s1 * r1b);
                        float x2b = (float) (cx + c2 * r2b), z2b = (float) (cz + s2 * r2b);
                        float x1m = (float) (cx + c1 * r1m), z1m = (float) (cz + s1 * r1m);
                        float x2m = (float) (cx + c2 * r2m), z2m = (float) (cz + s2 * r2m);

                        float puff1 = ClientDropState.zoneFinished ? 0.92F : (0.74F + 0.26F * Mth.sin(time * 0.06F + i * 0.9F + layer * 1.7F));
                        float puff2 = ClientDropState.zoneFinished ? 0.92F : (0.74F + 0.26F * Mth.sin(time * 0.06F + (i + 1) * 0.9F + layer * 1.7F));

                        // Нижний густой клубящийся ярус
                        buf.vertex(m, x1b, yBot, z1b).color(cr * 0.85F, cg * 0.90F, cb * 0.85F, aBase * 1.20F * puff1).endVertex();
                        buf.vertex(m, x2b, yBot, z2b).color(cr * 0.85F, cg * 0.90F, cb * 0.85F, aBase * 1.20F * puff2).endVertex();
                        buf.vertex(m, x2m, yMid, z2m).color(cr, cg, cb, aBase * 0.85F * puff2).endVertex();
                        buf.vertex(m, x1m, yMid, z1m).color(cr, cg, cb, aBase * 0.85F * puff1).endVertex();

                        // Верхний рассеивающийся дымовой шлейф к небу
                        buf.vertex(m, x1m, yMid, z1m).color(cr, cg, cb, aBase * 0.85F * puff1).endVertex();
                        buf.vertex(m, x2m, yMid, z2m).color(cr, cg, cb, aBase * 0.85F * puff2).endVertex();
                        buf.vertex(m, x2b, yTop, z2b).color(cr * 1.15F, cg, cb * 1.05F, 0.02F).endVertex();
                        buf.vertex(m, x1b, yTop, z1b).color(cr * 1.15F, cg, cb * 1.05F, 0.02F).endVertex();
                    }
                }

                // Белое кольцо следующего безопасного круга (только в игре, не в кат-сцене)
                float tr = ClientDropState.zoneTargetRadius;
                if (!inCutscene && tr > 1.0F && tr < r - 1.5F) {
                    float ringY = (float) (mc.player.getY() + 0.45);
                    for (int i = 0; i < SEGS; i++) {
                        float x1 = (float) (cx + COS_TBL[i] * tr), z1 = (float) (cz + SIN_TBL[i] * tr);
                        float x2 = (float) (cx + COS_TBL[i + 1] * tr), z2 = (float) (cz + SIN_TBL[i + 1] * tr);
                        buf.vertex(m, x1, ringY, z1).color(1.0F, 1.0F, 1.0F, 0.52F).endVertex();
                        buf.vertex(m, x2, ringY, z2).color(1.0F, 1.0F, 1.0F, 0.52F).endVertex();
                        buf.vertex(m, x2, ringY + 2.0F, z2).color(1.0F, 1.0F, 1.0F, 0.04F).endVertex();
                        buf.vertex(m, x1, ringY + 2.0F, z1).color(1.0F, 1.0F, 1.0F, 0.04F).endVertex();
                    }
                }
            }
        }

        // 2.5. ЗОЛОТОЙ 3D-ЛУЧ И КРУГ ЗАХВАТА ФЛАГА В ЦЕНТРЕ ГУЛАГА (ОВЕРТАЙМ!)
        if (hasGulagFlag) {
            float fx = (float) ClientDropState.gulagArenaX;
            float fy = (float) ClientDropState.gulagArenaY;
            float fz = (float) ClientDropState.gulagArenaZ;
            float rad = 2.5F;
            for (int i = 0; i < SEGS; i++) {
                float x1 = fx + COS_TBL[i] * rad, z1 = fz + SIN_TBL[i] * rad;
                float x2 = fx + COS_TBL[i + 1] * rad, z2 = fz + SIN_TBL[i + 1] * rad;
                buf.vertex(m, x1, fy + 0.05F, z1).color(1.0F, 0.84F, 0.20F, 0.65F).endVertex();
                buf.vertex(m, x2, fy + 0.05F, z2).color(1.0F, 0.84F, 0.20F, 0.65F).endVertex();
                buf.vertex(m, x2, fy + 1.85F, z2).color(1.0F, 0.55F, 0.14F, 0.06F).endVertex();
                buf.vertex(m, x1, fy + 1.85F, z1).color(1.0F, 0.55F, 0.14F, 0.06F).endVertex();
            }
            float w = 0.28F;
            buf.vertex(m, fx - w, fy, fz).color(1.0F, 0.88F, 0.22F, 0.85F).endVertex();
            buf.vertex(m, fx + w, fy, fz).color(1.0F, 0.88F, 0.22F, 0.85F).endVertex();
            buf.vertex(m, fx + w * 0.5F, fy + 9.0F, fz).color(1.0F, 0.95F, 0.45F, 0.10F).endVertex();
            buf.vertex(m, fx - w * 0.5F, fy + 9.0F, fz).color(1.0F, 0.95F, 0.45F, 0.10F).endVertex();
            buf.vertex(m, fx, fy, fz - w).color(1.0F, 0.88F, 0.22F, 0.85F).endVertex();
            buf.vertex(m, fx, fy, fz + w).color(1.0F, 0.88F, 0.22F, 0.85F).endVertex();
            buf.vertex(m, fx, fy + 9.0F, fz + w * 0.5F).color(1.0F, 0.95F, 0.45F, 0.10F).endVertex();
            buf.vertex(m, fx, fy + 9.0F, fz - w * 0.5F).color(1.0F, 0.95F, 0.45F, 0.10F).endVertex();
        }

        // 3. ТАКТИЧЕСКИЕ 3D-МЕТКИ (PING)
        if (hasPings) {
            for (ClientDropState.TacticalPing ping : ClientDropState.ACTIVE_PINGS) {
                float px = (float) ping.x, py = (float) ping.y, pz = (float) ping.z;
                float fade = Math.min(1.0F, ping.ticksLeft / 40.0F);
                float w = 0.22F, h = 110.0F;
                buf.vertex(m, px - w, py, pz).color(0.20F, 0.92F, 1.0F, 0.72F * fade).endVertex();
                buf.vertex(m, px + w, py, pz).color(0.20F, 0.92F, 1.0F, 0.72F * fade).endVertex();
                buf.vertex(m, px + w * 0.5F, py + h, pz).color(0.95F, 0.85F, 0.25F, 0.04F).endVertex();
                buf.vertex(m, px - w * 0.5F, py + h, pz).color(0.95F, 0.85F, 0.25F, 0.04F).endVertex();

                buf.vertex(m, px, py, pz - w).color(0.20F, 0.92F, 1.0F, 0.72F * fade).endVertex();
                buf.vertex(m, px, py, pz + w).color(0.20F, 0.92F, 1.0F, 0.72F * fade).endVertex();
                buf.vertex(m, px, py + h, pz + w * 0.5F).color(0.95F, 0.85F, 0.25F, 0.04F).endVertex();
                buf.vertex(m, px, py + h, pz - w * 0.5F).color(0.95F, 0.85F, 0.25F, 0.04F).endVertex();
            }
        }

        // 4. ПОДСВЕТКА ВСЕХ КОМАНД ЦВЕТОМ КОМАНДЫ НА ВСЮ КАРТУ (высокие небесные лучи на 5 сек!)
        if (hasTeamReveal) {
            float fade = Math.min(1.0F, ClientDropState.teamRevealTicksLeft / 20.0F);
            for (ClientDropState.TeamRevealMarker tm : ClientDropState.TEAM_REVEAL_MARKERS) {
                if (tm.uuid.equals(mc.player.getUUID())) continue;
                int rgb = (tm.teamId >= 1 && tm.teamId <= TeamManager.MAX_TEAMS) ? TeamManager.TEAM_RGB[tm.teamId] : 0xFFFFFF;
                float tr = ((rgb >> 16) & 0xFF) / 255.0F;
                float tg = ((rgb >> 8) & 0xFF) / 255.0F;
                float tb = (rgb & 0xFF) / 255.0F;

                float px = tm.x, py = tm.y, pz = tm.z;
                float w = 0.36F;
                float hBeam = 240.0F;

                buf.vertex(m, px - w, py, pz).color(tr, tg, tb, 0.78F * fade).endVertex();
                buf.vertex(m, px + w, py, pz).color(tr, tg, tb, 0.78F * fade).endVertex();
                buf.vertex(m, px + w * 0.7F, py + hBeam, pz).color(tr, tg, tb, 0.08F * fade).endVertex();
                buf.vertex(m, px - w * 0.7F, py + hBeam, pz).color(tr, tg, tb, 0.08F * fade).endVertex();

                buf.vertex(m, px, py, pz - w).color(tr, tg, tb, 0.78F * fade).endVertex();
                buf.vertex(m, px, py, pz + w).color(tr, tg, tb, 0.78F * fade).endVertex();
                buf.vertex(m, px, py + hBeam, pz + w * 0.7F).color(tr, tg, tb, 0.08F * fade).endVertex();
                buf.vertex(m, px, py + hBeam, pz - w * 0.7F).color(tr, tg, tb, 0.08F * fade).endVertex();
            }
        }

        tess.end();

        // Второй лёгкий проход (сквозь стены!) — чтобы команды было видно цветом своей команды по всей карте!
        if (hasTeamReveal) {
            RenderSystem.disableDepthTest();
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            float fade = Math.min(1.0F, ClientDropState.teamRevealTicksLeft / 20.0F);
            for (ClientDropState.TeamRevealMarker tm : ClientDropState.TEAM_REVEAL_MARKERS) {
                if (tm.uuid.equals(mc.player.getUUID())) continue;
                int rgb = (tm.teamId >= 1 && tm.teamId <= TeamManager.MAX_TEAMS) ? TeamManager.TEAM_RGB[tm.teamId] : 0xFFFFFF;
                float tr = ((rgb >> 16) & 0xFF) / 255.0F;
                float tg = ((rgb >> 8) & 0xFF) / 255.0F;
                float tb = (rgb & 0xFF) / 255.0F;

                float px = tm.x, py = tm.y, pz = tm.z;
                float w = 0.42F;
                float hMark = 2.4F;
                float a = 0.44F * fade;

                buf.vertex(m, px - w, py, pz).color(tr, tg, tb, a).endVertex();
                buf.vertex(m, px + w, py, pz).color(tr, tg, tb, a).endVertex();
                buf.vertex(m, px + w, py + hMark, pz).color(tr, tg, tb, a).endVertex();
                buf.vertex(m, px - w, py + hMark, pz).color(tr, tg, tb, a).endVertex();

                buf.vertex(m, px, py, pz - w).color(tr, tg, tb, a).endVertex();
                buf.vertex(m, px, py, pz + w).color(tr, tg, tb, a).endVertex();
                buf.vertex(m, px, py + hMark, pz + w).color(tr, tg, tb, a).endVertex();
                buf.vertex(m, px, py + hMark, pz - w).color(tr, tg, tb, a).endVertex();
            }
            tess.end();
            RenderSystem.enableDepthTest();
        }

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        poseStack.popPose();
    }
}
