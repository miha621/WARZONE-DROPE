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
 * Тактический 3D-браслет на левое запястье (Warzone v3.7.1):
 * - Матовый сине-серый корпус с 4 вертикальными прорезями справа, кнопкой слева, ремешком и застёжкой.
 * - Чёткое Z-разделение слоёв (корпус -> бирюзовый фон -> графика -> текст): НОЛЬ мерцания (Z-fighting)!
 * - Все трансформации с положительным детерминантом (+1): текст читается идеально чётко и не отсекается!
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

        // Плотный чёрный ремешок, обхватывающий левое запястье вокруг оси Y руки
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

        // Корпус браслета (-Z = передняя грань с экраном и 4 прорезями справа, +X = право, +Y = низ)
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

    /**
     * Отрисовка ремешка вокруг левого запястья (в локальных координатах руки).
     */
    public void renderStrapOnly(PoseStack ps, MultiBufferSource buffer, int packedLight) {
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.strapGroup.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }

    /**
     * Отрисовка браслета на левом запястье в 3-м лице.
     */
    public void renderOnWristThirdPerson(PoseStack ps, MultiBufferSource buffer, int packedLight) {
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.strapGroup.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        ps.pushPose();
        ps.translate(0.0F, 0.0F, -0.145F);
        ps.scale(0.45F, 0.45F, 0.45F);
        this.watchUnit.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        ps.popPose();
    }

    /**
     * Отрисовка самого корпуса браслета + живого LCD-экрана в пространстве watch_unit
     * (где +X = право, +Y = низ, -Z = прямо на камеру после RotX(180) в WristwatchAnimHandler!).
     */
    public void renderWatchUnitWithLiveScreen(PoseStack ps, MultiBufferSource buffer, int packedLight,
                                              Player player, float screenAlpha) {
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.watchUnit.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        if (screenAlpha > 0.05F && player != null) {
            renderLiveLcd(ps, buffer, player, screenAlpha);
        }
    }

    /**
     * Живой бирюзовый LCD-дисплей (в координатах watch_unit: +X право, +Y вниз, -Z к камере):
     * - z = 0.0F   : бирюзовый фон экрана и тёмная окантовка (на -0.0695F — далеко перед корпусом -0.0625F!)
     * - z = -1.2F  : зелёное пиксельное сердце, сегменты ЖИЗНЕЙ, зелёная черта, полоса фазы (НОЛЬ мерцания!)
     * - z = -2.4F  : весь текст (чёткий, яркий, 100% впереди фона и с правильной лицевой ориентацией!)
     */
    private void renderLiveLcd(PoseStack ps, MultiBufferSource buffer, Player player, float alpha) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;

        ps.pushPose();
        // Окно дисплея на текстуре: X in [-4.5..+2.5]/16 (центр -1.0/16 = -0.0625F, ширина 7.0/16 = 0.4375F),
        // Y in [-2.5..+2.25]/16 (центр -0.125/16 = -0.0078F, высота 4.75/16 = 0.2968F).
        // Выносим на -0.0695F (на 7 мм перед гранью корпуса -0.0625F -> полностью исключает Z-fighting с корпусом!)
        ps.translate(-0.0625F, -0.004F, -0.0695F);

        float screenW = 140.0F;
        float screenH = 95.0F;
        float scale = 0.434F / screenW;
        ps.scale(scale, scale, scale);
        ps.translate(-screenW * 0.5F, -screenH * 0.5F, 0.0F);

        Matrix4f mat = ps.last().pose();
        VertexConsumer quadBuf = buffer.getBuffer(RenderType.text(WHITE_TEX));
        int aInt = Mth.clamp((int) (255 * alpha), 0, 255);

        // --- СЛОЙ 0 (z = 0.0F): Бирюзовый светящийся LCD-фон ---
        fillRect(quadBuf, mat, 0, 0, screenW, screenH, 0.0F, 0xFF2D7893, aInt);
        // Тонкая тёмная рамка глубины (чуть впереди фона на z = -0.4F)
        fillRect(quadBuf, mat, 0, 0, screenW, 2.2F, -0.4F, 0xFF194557, aInt);
        fillRect(quadBuf, mat, 0, screenH - 2.2F, screenW, 2.2F, -0.4F, 0xFF194557, aInt);
        fillRect(quadBuf, mat, 0, 0, 2.2F, screenH, -0.4F, 0xFF194557, aInt);
        fillRect(quadBuf, mat, screenW - 2.2F, 0, 2.2F, screenH, -0.4F, 0xFF194557, aInt);

        // --- ДАННЫЕ ИЗ ClientDropState ---
        UUID myId = player.getUUID();
        int maxLives = Math.max(1, ClientDropState.maxLivesPerPlayer);
        int curLives = ClientDropState.isEliminatedSpectator(myId) ? 0 : Mth.clamp(ClientDropState.getPlayerLives(myId), 0, maxLives);
        int teamsLeft = ClientDropState.getAliveTeamsCount();
        int myTeam = ClientDropState.getPlayerTeam(myId);
        String myNick = player.getGameProfile().getName();
        if (myNick.length() > 15) myNick = myNick.substring(0, 15);

        List<String> mates = new ArrayList<>();
        if (myTeam > 0) {
            for (Map.Entry<UUID, Integer> e : ClientDropState.PLAYER_TEAMS.entrySet()) {
                if (e.getValue() == myTeam && !e.getKey().equals(myId)) {
                    String mn = ClientDropState.PLAYER_NAMES.getOrDefault(e.getKey(), "Союзник");
                    if (mn.length() > 9) mn = mn.substring(0, 9);
                    mates.add(mn);
                    if (mates.size() >= 3) break;
                }
            }
        }

        // --- СЛОЙ 1 (z = -1.2F): Пиксельное сердце, сегменты ЖИЗНЕЙ, зелёные полосы ---
        float uiZ = -1.2F;
        int greenCol = (curLives <= 1) ? 0xFFFF5248 : 0xFF62F04E;
        int dimSlotCol = 0xFF1A495A;

        drawPixelHeart(quadBuf, mat, 6.0F, 6.0F, 2.2F, uiZ, greenCol, aInt);

        float barX = 24.0F;
        float barY = 7.5F;
        float barTotalW = 78.0F;
        float barH = 8.5F;
        int slots = Math.min(10, Math.max(1, maxLives));
        float gap = 2.0F;
        float segW = (barTotalW - gap * (slots - 1)) / slots;
        for (int i = 0; i < slots; i++) {
            float sx = barX + i * (segW + gap);
            boolean filled = (maxLives <= 10) ? (i < curLives) : (i < Math.round((curLives / (float) maxLives) * slots));
            fillRect(quadBuf, mat, sx, barY, segW, barH, uiZ, filled ? greenCol : dimSlotCol, aInt);
        }

        // Зелёная полоса под счётчиком команд (без личного счёта!)
        fillRect(quadBuf, mat, 6.0F, 34.5F, 92.0F, 2.2F, uiZ, 0xFF62F04E, aInt);

        // Нижняя зелёная полоса прогресса фазы
        float pBarW = 128.0F;
        fillRect(quadBuf, mat, 6.0F, 85.5F, pBarW, 3.2F, uiZ, dimSlotCol, aInt);
        float pFrac = ClientDropState.zoneActive
                ? Mth.clamp(ClientDropState.zoneStage / (float) Math.max(1, ClientDropState.zoneTotalStages), 0.10F, 1.0F)
                : 0.15F;
        fillRect(quadBuf, mat, 6.0F, 85.5F, pBarW * pFrac, 3.2F, -1.6F, 0xFF62F04E, aInt);

        // --- СЛОЙ 2 (z = -2.4F): ВЕСЬ ТЕКСТ (100% перед фоном и графикой!) ---
        float txtZ = -2.4F;

        // 1) Счётчик жизней справа от полоски: "5/5"
        String livesTxt = curLives + "/" + maxLives;
        float livesScale = fitScale(font, livesTxt, 0.92F, 28.0F);
        drawLcdText(font, ps, buffer, livesTxt, 106.0F, 8.0F, txtZ, livesScale, greenCol, aInt);

        // 2) ОСТАЛОСЬ КОМАНД (личный счёт полностью убран!)
        String teamsTxt = "ОСТАЛОСЬ КОМАНД: " + teamsLeft;
        float teamsScale = fitScale(font, teamsTxt, 0.88F, screenW - 12.0F);
        drawLcdText(font, ps, buffer, teamsTxt, 6.0F, 23.5F, txtZ, teamsScale, 0xFFEAF8FF, aInt);

        // 3) Справа: Команда + Никнейм + Список напарников
        String teamHeader = (myTeam > 0) ? ("КОМАНДА #" + myTeam) : "РЕЖИМ: СОЛО";
        float hdrScale = fitScale(font, teamHeader, 0.80F, screenW - 12.0F);
        float hdrW = font.width(teamHeader) * hdrScale;
        drawLcdText(font, ps, buffer, teamHeader, screenW - 6.0F - hdrW, 40.5F, txtZ, hdrScale, 0xFF9AF4FF, aInt);

        float nickScale = fitScale(font, myNick, 0.94F, screenW - 12.0F);
        float nickW = font.width(myNick) * nickScale;
        drawLcdText(font, ps, buffer, myNick, screenW - 6.0F - nickW, 50.0F, txtZ, nickScale, 0xFFFFFFFF, aInt);

        String matesLine;
        if (myTeam <= 0) {
            matesLine = "Без напарников";
        } else if (mates.isEmpty()) {
            matesLine = "В отряде: один";
        } else {
            matesLine = String.join(", ", mates);
        }
        float mateScale = fitScale(font, matesLine, 0.74F, screenW - 12.0F);
        float mateW = font.width(matesLine) * mateScale;
        drawLcdText(font, ps, buffer, matesLine, screenW - 6.0F - mateW, 61.0F, txtZ, mateScale, 0xFFC8F0FA, aInt);

        // 4) Внизу: НОМЕР ФАЗЫ
        String phaseStr = ClientDropState.zoneActive
                ? ("НОМЕР ФАЗЫ: " + ClientDropState.zoneStage + " / " + Math.max(1, ClientDropState.zoneTotalStages))
                : "НОМЕР ФАЗЫ: 0 / " + Math.max(1, ClientDropState.zoneTotalStages);
        float phaseScale = fitScale(font, phaseStr, 0.92F, screenW - 12.0F);
        drawLcdText(font, ps, buffer, phaseStr, 6.0F, 74.0F, txtZ, phaseScale, 0xFFF2FAFF, aInt);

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

    // Порядок вершин (top-left -> bot-left -> bot-right -> top-right) даёт нормаль -Z (прямо на камеру после RotX(180)!)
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
