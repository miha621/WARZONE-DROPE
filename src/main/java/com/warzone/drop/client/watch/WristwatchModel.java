package com.warzone.drop.client.watch;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.client.ClientDropState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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
 * Тактический 3D-браслет на левое запястье (Warzone v3.7.0):
 * - Матовый сине-серый корпус с 4 вертикальными прорезями справа, кнопкой слева, ремешком и звеньями.
 * - Живой бирюзовый LCD-дисплей:
 *   • Сверху: пиксельное зелёное сердце + количество ЖИЗНЕЙ игрока (вместо полоски ХП).
 *   • Ниже: сколько команд осталось (без личного счёта!).
 *   • Справа: никнейм игрока и кто в команде.
 *   • Внизу: номер текущей фазы зоны + зелёная полоса прогресса.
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

        // Ремешок вокруг левого запястья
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

        // Корпус браслета (-Z = передняя грань с экраном и 4 прорезями справа)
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

    public void renderOnWristThirdPerson(PoseStack ps, MultiBufferSource buffer, int packedLight) {
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.strapGroup.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        ps.pushPose();
        ps.translate(0.0F, 0.0F, -0.155F);
        ps.scale(0.46F, 0.46F, 0.46F);
        this.watchUnit.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        ps.popPose();
    }

    public void renderFirstPersonWithLiveScreen(PoseStack ps, MultiBufferSource buffer, int packedLight,
                                                Player player, float screenAlpha) {
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        ps.pushPose();
        this.strapGroup.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        ps.popPose();

        ps.pushPose();
        ps.translate(0.0F, 0.0F, -0.175F);
        ps.scale(0.58F, 0.58F, 0.58F);
        this.watchUnit.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        if (screenAlpha > 0.05F && player != null) {
            renderLiveLcd(ps, buffer, player, screenAlpha);
        }
        ps.popPose();
    }

    private void renderLiveLcd(PoseStack ps, MultiBufferSource buffer, Player player, float alpha) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;

        ps.pushPose();
        // Экран расположен слева/по центру передней панели (-Z), оставляя справа 4 прорези динамика!
        // Корпус: X in [-5..+5]/16 = [-0.3125..+0.3125], Y in [-3..+3]/16 = [-0.1875..+0.1875]
        // При повороте Y=180 ось -X становится +X на экране -> сдвиг центра экрана по X = -0.058F
        ps.translate(-0.058F, 0.0F, -0.065F);
        ps.mulPose(Axis.YP.rotationDegrees(180.0F));

        float screenW = 140.0F;
        float screenH = 96.0F;
        float scale = 0.436F / screenW;
        ps.scale(scale, scale, scale);
        ps.translate(-screenW * 0.5F, -screenH * 0.5F, 0.0F);

        Matrix4f mat = ps.last().pose();
        VertexConsumer quadBuf = buffer.getBuffer(RenderType.text(WHITE_TEX));
        int aInt = Mth.clamp((int) (255 * alpha), 0, 255);

        // Бирюзовый LCD-фон + рамка глубины
        fillRect(quadBuf, mat, 0, 0, screenW, screenH, 0xFF2E7994, aInt);
        fillRect(quadBuf, mat, 0, 0, screenW, 2, 0xFF1A4658, aInt);
        fillRect(quadBuf, mat, 0, screenH - 2, screenW, 2, 0xFF1A4658, aInt);
        fillRect(quadBuf, mat, 0, 0, 2, screenH, 0xFF1A4658, aInt);
        fillRect(quadBuf, mat, screenW - 2, 0, 2, screenH, 0xFF1A4658, aInt);

        UUID myId = player.getUUID();
        int maxLives = Math.max(1, ClientDropState.maxLivesPerPlayer);
        int curLives = ClientDropState.isEliminatedSpectator(myId) ? 0 : Mth.clamp(ClientDropState.getPlayerLives(myId), 0, maxLives);
        int teamsLeft = ClientDropState.getAliveTeamsCount();
        int myTeam = ClientDropState.getPlayerTeam(myId);
        String myNick = player.getGameProfile().getName();
        if (myNick.length() > 14) myNick = myNick.substring(0, 14);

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

        // 1. ВЕРХ: Зелёное пиксельное сердце + КОЛИЧЕСТВО ЖИЗНЕЙ (вместо ХП!)
        int greenCol = (curLives <= 1) ? 0xFFFF5248 : 0xFF62F04E;
        int dimSlotCol = 0xFF1B4B5C;
        drawPixelHeart(quadBuf, mat, 6.0F, 6.0F, 2.2F, greenCol, aInt);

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
            fillRect(quadBuf, mat, sx, barY, segW, barH, filled ? greenCol : dimSlotCol, aInt);
        }
        drawLcdText(font, ps, buffer, curLives + "/" + maxLives, 106.0F, 8.0F, 0.90F, greenCol, aInt);

        // 2. ОСТАЛОСЬ КОМАНД (личный счёт полностью убран!)
        drawLcdText(font, ps, buffer, "ОСТАЛОСЬ КОМАНД: " + teamsLeft, 6.0F, 24.0F, 0.88F, 0xFFEAF8FF, aInt);
        fillRect(quadBuf, mat, 6.0F, 34.5F, 86.0F, 2.2F, 0xFF62F04E, aInt);

        // 3. ПРАВЫЙ БЛОК: Никнейм и состав команды
        String teamHeader = (myTeam > 0) ? ("КОМАНДА #" + myTeam) : "РЕЖИМ: СОЛО";
        float hdrScale = 0.80F;
        float hdrW = font.width(teamHeader) * hdrScale;
        drawLcdText(font, ps, buffer, teamHeader, screenW - 6.0F - hdrW, 41.0F, hdrScale, 0xFF9AF4FF, aInt);

        float nickScale = 0.92F;
        float nickW = font.width(myNick) * nickScale;
        drawLcdText(font, ps, buffer, myNick, screenW - 6.0F - nickW, 50.5F, nickScale, 0xFFFFFFFF, aInt);

        String matesLine;
        if (myTeam <= 0) {
            matesLine = "Без напарников";
        } else if (mates.isEmpty()) {
            matesLine = "В отряде: один";
        } else {
            matesLine = String.join(", ", mates);
        }
        float mateScale = 0.72F;
        float mateW = font.width(matesLine) * mateScale;
        if (mateW > screenW - 12.0F) {
            mateScale = (screenW - 12.0F) / Math.max(1.0F, font.width(matesLine));
            mateW = font.width(matesLine) * mateScale;
        }
        drawLcdText(font, ps, buffer, matesLine, screenW - 6.0F - mateW, 61.5F, mateScale, 0xFFC6EEF8, aInt);

        // 4. НИЗ: НОМЕР ФАЗЫ + зелёная полоса
        String phaseStr = ClientDropState.zoneActive
                ? ("НОМЕР ФАЗЫ: " + ClientDropState.zoneStage + " / " + Math.max(1, ClientDropState.zoneTotalStages))
                : "НОМЕР ФАЗЫ: ОЖИД.";
        drawLcdText(font, ps, buffer, phaseStr, 6.0F, 75.0F, 0.92F, 0xFFF2FAFF, aInt);

        float pBarW = 128.0F;
        fillRect(quadBuf, mat, 6.0F, 86.5F, pBarW, 3.0F, dimSlotCol, aInt);
        float pFrac = ClientDropState.zoneActive
                ? Mth.clamp(ClientDropState.zoneStage / (float) Math.max(1, ClientDropState.zoneTotalStages), 0.08F, 1.0F)
                : 0.15F;
        fillRect(quadBuf, mat, 6.0F, 86.5F, pBarW * pFrac, 3.0F, 0xFF62F04E, aInt);

        ps.popPose();
    }

    private static void drawLcdText(Font font, PoseStack ps, MultiBufferSource buffer,
                                    String text, float x, float y, float scale, int rgb, int alpha) {
        if (alpha <= 8) return;
        ps.pushPose();
        ps.translate(x, y, -0.15F);
        ps.scale(scale, scale, 1.0F);
        int argb = (alpha << 24) | (rgb & 0xFFFFFF);
        font.drawInBatch(text, 0.0F, 0.0F, argb, false, ps.last().pose(), buffer,
                Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    private static void drawPixelHeart(VertexConsumer vc, Matrix4f mat, float ox, float oy, float pxSize, int rgb, int alpha) {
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
                    fillRect(vc, mat, ox + c * pxSize, oy + r * pxSize, pxSize + 0.05F, pxSize + 0.05F, rgb, alpha);
                }
            }
        }
    }

    private static void fillRect(VertexConsumer vc, Matrix4f mat, float x, float y, float w, float h, int rgb, int alpha) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        float z = -0.05F;
        vc.vertex(mat, x,     y + h, z).color(r, g, b, alpha).uv(0.0F, 1.0F).uv2(LightTexture.FULL_BRIGHT).endVertex();
        vc.vertex(mat, x + w, y + h, z).color(r, g, b, alpha).uv(1.0F, 1.0F).uv2(LightTexture.FULL_BRIGHT).endVertex();
        vc.vertex(mat, x + w, y,     z).color(r, g, b, alpha).uv(1.0F, 0.0F).uv2(LightTexture.FULL_BRIGHT).endVertex();
        vc.vertex(mat, x,     y,     z).color(r, g, b, alpha).uv(0.0F, 0.0F).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay,
                               float r, float g, float b, float a) {
        this.strapGroup.render(ps, vc, light, overlay, r, g, b, a);
        this.watchUnit.render(ps, vc, light, overlay, r, g, b, a);
    }
}
