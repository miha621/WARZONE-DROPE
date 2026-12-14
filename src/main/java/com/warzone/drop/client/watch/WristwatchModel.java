package com.warzone.drop.client.watch;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.client.ClientDropState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Тактический 3D-браслет на левое запястье (Warzone v3.7.2):
 * - Матовый сине-серый корпус с 4 вертикальными прорезями справа, кнопкой слева, ремешком и застёжкой.
 * - Живой бирюзовый LCD-дисплей без мерцания (строгое Z-разделение слоёв):
 *   • Сверху: пиксельное сердце + количество твоих ЖИЗНЕЙ (вместо ХП).
 *   • Ниже: сколько команд осталось (без личного счёта).
 *   • Центр: твой ник, номер отряда и список напарников с их жизнями (мёртвый напарник — серый ник,
 *     перечёркнутый тонкой красной линией!).
 *   • Внизу: номер фазы зоны + зелёная полоса прогресса.
 */
public class WristwatchModel extends Model {
    public static final ResourceLocation TEXTURE =
            new ResourceLocation(WarzoneDropMod.MOD_ID, "textures/entity/tactical_watch.png");
    private static final ResourceLocation WHITE_TEX =
            new ResourceLocation("minecraft", "textures/misc/white.png");

    private final ModelPart watchUnit;
    private final ModelPart strapGroup;

    public WristwatchModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.watchUnit = root.getChild("watch_unit");
        this.strapGroup = root.getChild("strap_group");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition strap = root.addOrReplaceChild("strap_group",
                CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-2.5F, -1.5F, -2.5F, 5, 3, 5, new CubeDeformation(-0.10F)),
                PartPose.ZERO);
        strap.addOrReplaceChild("clasp_1",
                CubeListBuilder.create().texOffs(22, 10).addBox(-1.0F, -0.5F, -1.0F, 2, 1, 2, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(1.6F, 1.45F, -1.8F, 0.0F, 0.35F, 0.25F));
        strap.addOrReplaceChild("clasp_2",
                CubeListBuilder.create().texOffs(22, 10).addBox(-1.0F, -0.5F, -1.0F, 2, 1, 2, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(2.15F, 1.95F, -0.6F, 0.0F, 0.35F, 0.35F));

        PartDefinition unit = root.addOrReplaceChild("watch_unit",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -3.0F, -1.0F, 10, 6, 2, new CubeDeformation(0.0F)),
                PartPose.ZERO);
        unit.addOrReplaceChild("side_button",
                CubeListBuilder.create().texOffs(46, 0).addBox(-5.55F, -2.0F, -0.5F, 1, 4, 1, new CubeDeformation(-0.18F)),
                PartPose.ZERO);
        unit.addOrReplaceChild("lug_top",
                CubeListBuilder.create().texOffs(32, 10).addBox(-3.0F, -3.55F, -0.4F, 6, 1, 1, new CubeDeformation(-0.12F)),
                PartPose.ZERO);
        unit.addOrReplaceChild("lug_bot",
                CubeListBuilder.create().texOffs(32, 10).addBox(-3.0F, 2.55F, -0.4F, 6, 1, 1, new CubeDeformation(-0.12F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void renderStrapOnly(PoseStack ps, MultiBufferSource buffer, int packedLight) {
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.strapGroup.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }

    public void renderOnWristThirdPerson(PoseStack ps, MultiBufferSource buffer, int packedLight) {
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.strapGroup.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        ps.pushPose();
        ps.translate(0.0F, 0.0F, -0.145F);
        ps.scale(0.45F, 0.45F, 0.45F);
        this.watchUnit.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        ps.popPose();
    }

    public void renderWatchUnitWithLiveScreen(PoseStack ps, MultiBufferSource buffer, int packedLight,
                                              Player player, float screenAlpha) {
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.watchUnit.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        if (screenAlpha > 0.05F && player != null) {
            renderLiveLcd(ps, buffer, player, screenAlpha);
        }
    }

    private static class MateInfo {
        final String name;
        final int lives;
        final boolean dead;
        final boolean downed;

        MateInfo(String name, int lives, boolean dead, boolean downed) {
            this.name = name;
            this.lives = lives;
            this.dead = dead;
            this.downed = downed;
        }
    }

    private void renderLiveLcd(PoseStack ps, MultiBufferSource buffer, Player player, float alpha) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;

        ps.pushPose();
        ps.translate(-0.0625F, -0.004F, -0.0695F);

        float screenW = 140.0F;
        float screenH = 95.0F;
        float scale = 0.434F / screenW;
        ps.scale(scale, scale, scale);
        ps.translate(-screenW * 0.5F, -screenH * 0.5F, 0.0F);

        Matrix4f mat = ps.last().pose();
        VertexConsumer quadBuf = buffer.getBuffer(RenderType.text(WHITE_TEX));
        int aInt = Mth.clamp((int) (255 * alpha), 0, 255);

        // --- СЛОЙ 0 (z = 0.0F): Бирюзовый LCD-фон и рамка ---
        fillRect(quadBuf, mat, 0, 0, screenW, screenH, 0.0F, 0xFF2D7893, aInt);
        fillRect(quadBuf, mat, 0, 0, screenW, 2.2F, -0.4F, 0xFF194557, aInt);
        fillRect(quadBuf, mat, 0, screenH - 2.2F, screenW, 2.2F, -0.4F, 0xFF194557, aInt);
        fillRect(quadBuf, mat, 0, 0, 2.2F, screenH, -0.4F, 0xFF194557, aInt);
        fillRect(quadBuf, mat, screenW - 2.2F, 0, 2.2F, screenH, -0.4F, 0xFF194557, aInt);

        // --- СБОР ДАННЫХ ИГРОКА И КОМАНДЫ ---
        UUID myId = player.getUUID();
        int maxLives = Math.max(1, ClientDropState.maxLivesPerPlayer);
        int curLives = ClientDropState.isEliminatedSpectator(myId) ? 0 : Mth.clamp(ClientDropState.getPlayerLives(myId), 0, maxLives);
        int teamsLeft = ClientDropState.getAliveTeamsCount();
        int myTeam = ClientDropState.getPlayerTeam(myId);
        String myNick = player.getGameProfile().getName();
        if (myNick.length() > 13) myNick = myNick.substring(0, 13);

        List<MateInfo> mates = new ArrayList<>();
        if (myTeam > 0) {
            for (Map.Entry<UUID, Integer> e : ClientDropState.PLAYER_TEAMS.entrySet()) {
                if (e.getValue() == myTeam && !e.getKey().equals(myId)) {
                    UUID uid = e.getKey();
                    String mn = ClientDropState.PLAYER_NAMES.getOrDefault(uid, "Союзник");
                    if (mn.length() > 12) mn = mn.substring(0, 12);
                    boolean isSpec = ClientDropState.isEliminatedSpectator(uid);
                    int mLives = isSpec ? 0 : Mth.clamp(ClientDropState.getPlayerLives(uid), 0, maxLives);
                    boolean isDead = isSpec || mLives <= 0;
                    boolean isDowned = false;
                    if (!isDead && mc.level != null) {
                        Player pl = mc.level.getPlayerByUUID(uid);
                        if (pl != null) isDowned = ClientDropState.isPlayerDowned(pl.getId());
                    }
                    mates.add(new MateInfo(mn, mLives, isDead, isDowned));
                    if (mates.size() >= 3) break;
                }
            }
        }

        // --- СЛОЙ 1 (z = -1.2F): Пиксельное сердце, сегменты ЖИЗНЕЙ, зелёные линии ---
        float uiZ = -1.2F;
        int greenCol = (curLives <= 1) ? 0xFFFF5248 : 0xFF62F04E;
        int dimSlotCol = 0xFF1A495A;

        drawPixelHeart(quadBuf, mat, 6.0F, 5.5F, 2.0F, uiZ, greenCol, aInt);

        float barX = 23.0F;
        float barY = 7.0F;
        float barTotalW = 79.0F;
        float barH = 8.0F;
        int slots = Math.min(10, Math.max(1, maxLives));
        float gap = 2.0F;
        float segW = (barTotalW - gap * (slots - 1)) / slots;
        for (int i = 0; i < slots; i++) {
            float sx = barX + i * (segW + gap);
            boolean filled = (maxLives <= 10) ? (i < curLives) : (i < Math.round((curLives / (float) maxLives) * slots));
            fillRect(quadBuf, mat, sx, barY, segW, barH, uiZ, filled ? greenCol : dimSlotCol, aInt);
        }

        // Зелёная линия под «ОСТАЛОСЬ КОМАНД»
        fillRect(quadBuf, mat, 6.0F, 30.5F, 92.0F, 2.0F, uiZ, 0xFF62F04E, aInt);

        // Тонкая разделительная полоса перед блоком фазы внизу
        fillRect(quadBuf, mat, 6.0F, 72.5F, 128.0F, 0.9F, uiZ, 0xFF1D5266, aInt);

        // Нижняя зелёная полоса прогресса фазы
        float pBarW = 128.0F;
        fillRect(quadBuf, mat, 6.0F, 86.0F, pBarW, 3.0F, uiZ, dimSlotCol, aInt);
        float pFrac = ClientDropState.zoneActive
                ? Mth.clamp(ClientDropState.zoneStage / (float) Math.max(1, ClientDropState.zoneTotalStages), 0.10F, 1.0F)
                : 0.15F;
        fillRect(quadBuf, mat, 6.0F, 86.0F, pBarW * pFrac, 3.0F, -1.6F, 0xFF62F04E, aInt);

        // Мини-сердца у каждого напарника (рисуем в квад-буфер до текста!)
        float mateStartY = 44.5F;
        float mateRowH = 9.0F;
        for (int i = 0; i < mates.size(); i++) {
            MateInfo mi = mates.get(i);
            float ry = mateStartY + i * mateRowH;
            int heartCol = mi.dead ? 0xFF7B858C : (mi.downed || mi.lives <= 1 ? 0xFFFF5248 : 0xFF62F04E);
            drawPixelHeart(quadBuf, mat, 111.5F, ry + 0.8F, 1.05F, uiZ, heartCol, aInt);
        }

        // --- СЛОЙ 2 (z = -2.4F): ВЕСЬ ТЕКСТ (гарантированно перед графикой и фоном!) ---
        float txtZ = -2.4F;

        // 1) Счётчик твоих жизней справа от полоски: "4/5"
        String livesTxt = curLives + "/" + maxLives;
        float livesScale = fitScale(font, livesTxt, 0.90F, 28.0F);
        drawLcdText(font, ps, buffer, livesTxt, 106.0F, 7.2F, txtZ, livesScale, greenCol, aInt);

        // 2) ОСТАЛОСЬ КОМАНД (личный счёт полностью убран!)
        String teamsTxt = "ОСТАЛОСЬ КОМАНД: " + teamsLeft;
        float teamsScale = fitScale(font, teamsTxt, 0.84F, screenW - 12.0F);
        drawLcdText(font, ps, buffer, teamsTxt, 6.0F, 20.5F, txtZ, teamsScale, 0xFFEAF8FF, aInt);

        // 3) СТРОКА ОТРЯДА И ТВОЕГО НИКА (y = 35.0F)
        String teamHeader = (myTeam > 0) ? ("ОТРЯД #" + myTeam) : "СОЛО";
        drawLcdText(font, ps, buffer, teamHeader, 6.0F, 35.0F, txtZ, 0.78F, 0xFF9AF4FF, aInt);

        float nickScale = fitScale(font, myNick, 0.82F, 76.0F);
        float nickW = font.width(myNick) * nickScale;
        drawLcdText(font, ps, buffer, myNick, screenW - 6.0F - nickW, 35.0F, txtZ, nickScale, 0xFFFFFFFF, aInt);

        // 4) СПИСОК НАПАРНИКОВ С ЖИЗНЯМИ (мертвый = СЕРЫЙ НИК + ТОНКАЯ КРАСНАЯ ЗАЧЁРКИВАЮЩАЯ ПОЛОСА!)
        if (myTeam <= 0) {
            String soloNote = "Без напарников";
            float sw = font.width(soloNote) * 0.75F;
            drawLcdText(font, ps, buffer, soloNote, screenW - 6.0F - sw, 51.0F, txtZ, 0.75F, 0xFFB8DEE8, aInt);
        } else if (mates.isEmpty()) {
            String aloneNote = "В отряде: один";
            float aw = font.width(aloneNote) * 0.75F;
            drawLcdText(font, ps, buffer, aloneNote, screenW - 6.0F - aw, 51.0F, txtZ, 0.75F, 0xFFB8DEE8, aInt);
        } else {
            for (int i = 0; i < mates.size(); i++) {
                MateInfo mi = mates.get(i);
                float ry = mateStartY + i * mateRowH;
                float mScale = fitScale(font, mi.name, 0.76F, 98.0F);
                int nameCol = mi.dead ? 0xFF949CA4 : (mi.downed ? 0xFFFFB278 : 0xFFE4F8FF);

                drawLcdText(font, ps, buffer, mi.name, 6.0F, ry, txtZ, mScale, nameCol, aInt);

                // Если напарник мёртв — перечёркиваем его серый ник тонкой красной полосой!
                if (mi.dead) {
                    float mWidth = font.width(mi.name) * mScale;
                    VertexConsumer strikeBuf = buffer.getBuffer(RenderType.text(WHITE_TEX));
                    fillRect(strikeBuf, mat, 5.2F, ry + 2.85F, mWidth + 1.6F, 0.95F, -3.1F, 0xFFE63232, aInt);
                }

                // Счётчик жизней напарника справа от мини-сердца
                String mLivesStr = mi.dead ? "0" : String.valueOf(mi.lives);
                int mLivesCol = mi.dead ? 0xFF949CA4 : (mi.downed || mi.lives <= 1 ? 0xFFFF5248 : 0xFF62F04E);
                drawLcdText(font, ps, buffer, mLivesStr, 121.0F, ry, txtZ, 0.76F, mLivesCol, aInt);
            }
        }

        // 5) НИЗ: НОМЕР ФАЗЫ
        String phaseStr = ClientDropState.zoneActive
                ? ("НОМЕР ФАЗЫ: " + ClientDropState.zoneStage + " / " + Math.max(1, ClientDropState.zoneTotalStages))
                : "НОМЕР ФАЗЫ: 0 / " + Math.max(1, ClientDropState.zoneTotalStages);
        float phaseScale = fitScale(font, phaseStr, 0.88F, screenW - 12.0F);
        drawLcdText(font, ps, buffer, phaseStr, 6.0F, 75.5F, txtZ, phaseScale, 0xFFF2FAFF, aInt);

        ps.popPose();
    }

    private static float fitScale(Font font, String text, float desired, float maxW) {
        int rawW = font.width(text);
        if (rawW <= 0) return desired;
        return Math.min(desired, maxW / (float) rawW);
    }

    private static void drawLcdText(Font font, PoseStack ps, MultiBufferSource buffer,
                                    String text, float x, float y, float z, float scale, int rgb, int alpha) {
        if (alpha <= 8) return;
        ps.pushPose();
        ps.translate(x, y, z);
        ps.scale(scale, scale, 1.0F);
        int argb = (alpha << 24) | (rgb & 0xFFFFFF);
        font.drawInBatch(text, 0.0F, 0.0F, argb, false, ps.last().pose(), buffer,
                Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    private static void drawPixelHeart(VertexConsumer vc, Matrix4f mat, float ox, float oy,
                                       float pxSize, float z, int rgb, int alpha) {
        String[] rows = {
                ".##.##.",
                "#######",
                "#######",
                ".#####.",
                "..###..",
                "...#..."
        };
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            for (int c = 0; c < row.length(); c++) {
                if (row.charAt(c) == '#') {
                    fillRect(vc, mat, ox + c * pxSize, oy + r * pxSize, pxSize + 0.05F, pxSize + 0.05F, z, rgb, alpha);
                }
            }
        }
    }

    private static void fillRect(VertexConsumer vc, Matrix4f mat, float x, float y, float w, float h,
                                 float z, int rgb, int alpha) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        vc.vertex(mat, x,     y,     z).color(r, g, b, alpha).uv(0.0F, 0.0F).uv2(LightTexture.FULL_BRIGHT).endVertex();
        vc.vertex(mat, x,     y + h, z).color(r, g, b, alpha).uv(0.0F, 1.0F).uv2(LightTexture.FULL_BRIGHT).endVertex();
        vc.vertex(mat, x + w, y + h, z).color(r, g, b, alpha).uv(1.0F, 1.0F).uv2(LightTexture.FULL_BRIGHT).endVertex();
        vc.vertex(mat, x + w, y,     z).color(r, g, b, alpha).uv(1.0F, 0.0F).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay,
                               float r, float g, float b, float a) {
        this.strapGroup.render(ps, vc, light, overlay, r, g, b, a);
        this.watchUnit.render(ps, vc, light, overlay, r, g, b, a);
    }
}
