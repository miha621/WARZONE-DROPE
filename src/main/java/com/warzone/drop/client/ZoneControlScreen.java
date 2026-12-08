package com.warzone.drop.client;

import com.warzone.drop.data.GasZoneManager;
import com.warzone.drop.network.ConfigureZoneC2SPacket;
import com.warzone.drop.network.ModMessages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Генератор газовой зоны (Warzone v2.9.4):
 * - Детализированная 160x160 спутниково-топографическая карта местности с 3D-рельефом, водой,
 *   изолиниями, секторной сеткой A1-D4, зумом (+/- и колёсико) и кликом для точного выбора центра зоны!
 * - Индивидуальный таймер сужения для каждой фазы (< Ф1..Ф30 >) и стоп-радиус!
 */
public class ZoneControlScreen extends Screen {
    private final BlockPos origin;
    private double centerX, centerZ;
    private float startRadius;
    private float finalRadius;
    private int totalStages;
    private int waitSec;
    private final int[] stageShrinkSecs = new int[GasZoneManager.MAX_STAGES];
    private int selectedPhase = 1;
    private float baseDmg;
    private double mapViewRadius;

    private int panelLeft, panelTop, panelW, panelH;
    private int mapX, mapY, mapSize = 152;
    private EditBox cxBox, czBox, radiusBox, finalRadiusBox, stagesBox, waitBox, phaseShrinkBox, dmgBox;

    public ZoneControlScreen(BlockPos origin) {
        super(Component.literal("Генератор газовой зоны"));
        this.origin = origin;
        this.centerX = GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterX : origin.getX();
        this.centerZ = GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterZ : origin.getZ();
        this.startRadius = GasZoneManager.cfgStartRadius;
        this.finalRadius = GasZoneManager.cfgFinalRadius;
        this.totalStages = GasZoneManager.cfgTotalStages;
        this.waitSec = GasZoneManager.cfgWaitSeconds;
        for (int i = 0; i < GasZoneManager.MAX_STAGES; i++) {
            this.stageShrinkSecs[i] = GasZoneManager.getStageShrinkSeconds(i);
        }
        this.baseDmg = GasZoneManager.cfgBaseDamage;
        this.mapViewRadius = Math.max(80.0, this.startRadius * 1.25);
    }

    @Override
    protected void init() {
        super.init();
        panelW = Math.min(472, this.width - 10);
        panelH = Math.min(276, this.height - 10);
        panelLeft = (this.width - panelW) / 2;
        panelTop = (this.height - panelH) / 2;

        mapX = panelLeft + 12;
        mapY = panelTop + 30;

        rebuildMap();

        int rx = mapX + mapSize + 12;
        int rw = panelLeft + panelW - 12 - rx;
        int halfW = (rw - 4) / 2;
        int fieldW = 70;

        this.cxBox = makeBox(mapX + 14, mapY + mapSize + 5, 44, String.valueOf((int) centerX));
        this.czBox = makeBox(mapX + 70, mapY + mapSize + 5, 44, String.valueOf((int) centerZ));

        // Кнопки масштабирования спутниковой карты (+ / -)
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> adjustZoom(0.75))
                .bounds(mapX + mapSize - 34, mapY + mapSize + 5, 16, 16).build());
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> adjustZoom(1.35))
                .bounds(mapX + mapSize - 16, mapY + mapSize + 5, 16, 16).build());

        this.addRenderableWidget(Button.builder(Component.literal("Центр = моя позиция"), b -> {
            centerX = origin.getX(); centerZ = origin.getZ();
            cxBox.setValue(String.valueOf((int) centerX));
            czBox.setValue(String.valueOf((int) centerZ));
            rebuildMap();
        }).bounds(mapX, mapY + mapSize + 25, mapSize, 17).build());

        int tabW = 50;
        this.addRenderableWidget(Button.builder(Component.literal("§e✈ Выс."), b ->
                Minecraft.getInstance().setScreen(new FlightControlScreen(origin)))
                .bounds(mapX, mapY + mapSize + 46, tabW, 17).build());
        this.addRenderableWidget(Button.builder(Component.literal("§b★ Ком."), b ->
                Minecraft.getInstance().setScreen(new TeamControlScreen(origin)))
                .bounds(mapX + tabW + 2, mapY + mapSize + 46, tabW, 17).build());
        this.addRenderableWidget(Button.builder(Component.literal("§6🛒 Лут"), b ->
                Minecraft.getInstance().setScreen(new LootControlScreen(origin)))
                .bounds(mapX + (tabW + 2) * 2, mapY + mapSize + 46, tabW, 17).build());

        // Правая колонка параметров
        this.radiusBox      = makeBox(rx + rw - fieldW, panelTop + 26, fieldW, String.valueOf((int) startRadius));
        this.radiusBox.setResponder(s -> {
            float r = (float) parseD(s, startRadius);
            if (r >= 20.0F && Math.abs(r - startRadius) > 1.0F) {
                startRadius = r;
                mapViewRadius = Math.max(80.0, startRadius * 1.25);
                rebuildMap();
            }
        });
        this.finalRadiusBox = makeBox(rx + rw - fieldW, panelTop + 45, fieldW, String.valueOf((int) finalRadius));
        this.stagesBox      = makeBox(rx + rw - fieldW, panelTop + 64, fieldW, String.valueOf(totalStages));
        this.stagesBox.setResponder(s -> {
            int st = Mth.clamp(parseI(s, totalStages), 1, GasZoneManager.MAX_STAGES);
            if (selectedPhase > st) {
                selectedPhase = st;
                if (phaseShrinkBox != null) phaseShrinkBox.setValue(String.valueOf(stageShrinkSecs[selectedPhase - 1]));
            }
        });
        this.waitBox        = makeBox(rx + rw - fieldW, panelTop + 83, fieldW, String.valueOf(waitSec));

        // Индивидуальный таймер сужения для каждой фазы
        int shrinkRowY = panelTop + 102;
        int boxW = 46;
        int boxX = rx + rw - boxW;
        int nextX = boxX - 18;
        int prevX = nextX - 44;

        this.addRenderableWidget(Button.builder(Component.literal("<"), b -> switchSelectedPhase(-1))
                .bounds(prevX, shrinkRowY, 16, 16).build());
        this.addRenderableWidget(Button.builder(Component.literal(">"), b -> switchSelectedPhase(1))
                .bounds(nextX, shrinkRowY, 16, 16).build());

        this.phaseShrinkBox = makeBox(boxX, shrinkRowY, boxW, String.valueOf(stageShrinkSecs[selectedPhase - 1]));
        this.phaseShrinkBox.setResponder(s -> {
            int val = parseI(s, -1);
            if (val >= 1) stageShrinkSecs[selectedPhase - 1] = val;
        });

        this.dmgBox = makeBox(rx + rw - fieldW, panelTop + 132, fieldW, String.valueOf(baseDmg));

        this.addRenderableWidget(Button.builder(Component.literal("§eСохранить для игры"), b -> {
            sendPacket(0);
            this.onClose();
        }).bounds(rx, panelTop + 174, rw, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("§a▶ ЗАПУСТИТЬ ЗОНУ СЕЙЧАС"), b -> {
            sendPacket(1);
            this.onClose();
        }).bounds(rx, panelTop + 196, rw, 22).build());

        this.addRenderableWidget(Button.builder(Component.literal("§c■ Стоп"), b -> {
            sendPacket(2);
            this.onClose();
        }).bounds(rx, panelTop + 224, halfW, 18).build());
        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> this.onClose())
                .bounds(rx + halfW + 4, panelTop + 224, halfW, 18).build());
    }

    private void rebuildMap() {
        TacticalMapRenderer.rebuildTerrain(origin.getX(), origin.getZ(), mapViewRadius);
    }

    private void adjustZoom(double factor) {
        double next = Mth.clamp(mapViewRadius * factor, 40.0, 4000.0);
        if (Math.abs(next - mapViewRadius) > 1.0) {
            mapViewRadius = next;
            rebuildMap();
        }
    }

    private void switchSelectedPhase(int delta) {
        int curVal = parseI(phaseShrinkBox.getValue(), stageShrinkSecs[selectedPhase - 1]);
        if (curVal >= 1) stageShrinkSecs[selectedPhase - 1] = curVal;

        int maxP = Mth.clamp(parseI(stagesBox.getValue(), totalStages), 1, GasZoneManager.MAX_STAGES);
        selectedPhase += delta;
        if (selectedPhase < 1) selectedPhase = maxP;
        if (selectedPhase > maxP) selectedPhase = 1;
        phaseShrinkBox.setValue(String.valueOf(stageShrinkSecs[selectedPhase - 1]));
    }

    private EditBox makeBox(int x, int y, int w, String val) {
        EditBox box = new EditBox(this.font, x, y, w, 16, Component.literal(""));
        box.setMaxLength(12);
        box.setValue(val);
        this.addRenderableWidget(box);
        return box;
    }

    private void readAllFields() {
        centerX = parseD(cxBox.getValue(), centerX);
        centerZ = parseD(czBox.getValue(), centerZ);
        startRadius = Math.max(5.0F, (float) parseD(radiusBox.getValue(), startRadius));
        finalRadius = Mth.clamp((float) parseD(finalRadiusBox.getValue(), finalRadius), 0.0F, startRadius);
        totalStages = Mth.clamp(parseI(stagesBox.getValue(), totalStages), 1, GasZoneManager.MAX_STAGES);
        waitSec = Math.max(1, parseI(waitBox.getValue(), waitSec));
        int curPhaseVal = parseI(phaseShrinkBox.getValue(), stageShrinkSecs[selectedPhase - 1]);
        if (curPhaseVal >= 1) stageShrinkSecs[selectedPhase - 1] = curPhaseVal;
        baseDmg = Math.max(0.1F, (float) parseD(dmgBox.getValue(), baseDmg));
    }

    private int parseI(String s, int fb) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return fb; } }
    private double parseD(String s, double fb) { try { return Double.parseDouble(s.trim().replace(',', '.')); } catch (Exception e) { return fb; } }

    private void sendPacket(int mode) {
        readAllFields();
        int[] slice = new int[totalStages];
        for (int i = 0; i < totalStages; i++) slice[i] = Math.max(1, stageShrinkSecs[i]);
        GasZoneManager.updateConfig(centerX, centerZ, startRadius, finalRadius, totalStages, waitSec, slice, baseDmg);
        ModMessages.sendToServer(new ConfigureZoneC2SPacket(
                centerX, centerZ, startRadius, finalRadius, totalStages, waitSec, slice, baseDmg, mode));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= mapX && mouseX <= mapX + mapSize && mouseY >= mapY && mouseY <= mapY + mapSize) {
            adjustZoom(delta > 0 ? 0.82 : 1.22);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= mapX && mouseX <= mapX + mapSize && mouseY >= mapY && mouseY <= mapY + mapSize) {
            centerX = Math.round(TacticalMapRenderer.pxToWorld(mouseX, origin.getX(), mapViewRadius, mapX, mapSize));
            centerZ = Math.round(TacticalMapRenderer.pxToWorld(mouseY, origin.getZ(), mapViewRadius, mapY, mapSize));
            cxBox.setValue(String.valueOf((int) centerX));
            czBox.setValue(String.valueOf((int) centerZ));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.fill(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH, 0xEE0B140E);
        g.renderOutline(panelLeft, panelTop, panelW, panelH, 0xFF38E868);
        g.fill(panelLeft + 1, panelTop + 1, panelLeft + panelW - 1, panelTop + 22, 0xFF142818);
        g.drawCenteredString(this.font, "§a☢ ГЕНЕРАТОР ГАЗОВОЙ ЗОНЫ — СПУТНИКОВАЯ КАРТА", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        // 1. Детализированная 160x160 спутниково-топографическая карта местности!
        TacticalMapRenderer.renderMapBaseAndOverlays(
                g, this.font, mapX, mapY, mapSize,
                origin.getX(), origin.getZ(), mapViewRadius,
                mouseX, mouseY, 0xFF38E868
        );

        // 2. Кольца фаз газовой зоны и финальный стоп-радиус прямо поверх реального рельефа!
        int previewStages = Mth.clamp(parseI(stagesBox.getValue(), totalStages), 1, GasZoneManager.MAX_STAGES);
        float curStartR = Math.max(5.0F, (float) parseD(radiusBox.getValue(), startRadius));
        float curFinalR = Mth.clamp((float) parseD(finalRadiusBox.getValue(), finalRadius), 0.0F, curStartR);
        double curCx = parseD(cxBox.getValue(), centerX);
        double curCz = parseD(czBox.getValue(), centerZ);

        int zCxPx = TacticalMapRenderer.worldToPx(curCx, origin.getX(), mapViewRadius, mapX, mapSize);
        int zCzPx = TacticalMapRenderer.worldToPx(curCz, origin.getZ(), mapViewRadius, mapY, mapSize);
        float startRadPx = (float) ((curStartR / (mapViewRadius * 2.0)) * mapSize);

        // Стартовое кольцо газа (яркий зелёный, толщина 2)
        if (startRadPx >= 2.0F && startRadPx <= mapSize * 1.6F) {
            TacticalMapRenderer.drawCircle(g, zCxPx, zCzPx, startRadPx, mapX, mapY, mapSize, 0xFF38F56A, false, 2);
        }

        // Промежуточные фазы (жёлтые пунктирные) и финальный стоп-радиус (яркий голубой!)
        int drawStages = Math.min(previewStages, 10);
        for (int s = 1; s <= drawStages; s++) {
            float radVal = Mth.lerp((float) s / drawStages, curStartR, curFinalR);
            float radPx = (float) ((radVal / (mapViewRadius * 2.0)) * mapSize);
            if (radPx < 2.0F || radPx > mapSize * 1.6F) continue;
            boolean isFinal = (s == drawStages);
            int col = isFinal ? 0xFF38E0FF : 0xBBEAD842;
            TacticalMapRenderer.drawCircle(g, zCxPx, zCzPx, radPx, mapX, mapY, mapSize, col, !isFinal, isFinal ? 2 : 1);
        }

        // Прицельный крестик центра зоны (точка взрыва баллистической ракеты!)
        if (TacticalMapRenderer.isInside(zCxPx, zCzPx, mapX, mapY, mapSize)) {
            g.fill(zCxPx - 4, zCzPx, zCxPx + 5, zCzPx + 1, 0xFFFF4A42);
            g.fill(zCxPx, zCzPx - 4, zCxPx + 1, zCzPx + 5, 0xFFFF4A42);
            g.fill(zCxPx - 1, zCzPx - 1, zCxPx + 2, zCzPx + 2, 0xFFFFFFFF);
        }

        g.drawString(this.font, "§7X:", mapX + 2, mapY + mapSize + 9, 0xFFFFFF);
        g.drawString(this.font, "§7Z:", mapX + 60, mapY + mapSize + 9, 0xFFFFFF);

        int rx = mapX + mapSize + 12;
        int rw = panelLeft + panelW - 12 - rx;
        g.drawString(this.font, "§fСтартовый радиус (м):", rx, panelTop + 30, 0xFFFFFF);
        g.drawString(this.font, "§bСтоп-радиус зоны (м):", rx, panelTop + 49, 0xFFFFFF);
        g.drawString(this.font, "§fФаз сужения (1-30):", rx, panelTop + 68, 0xFFFFFF);
        g.drawString(this.font, "§fОжидание (сек):", rx, panelTop + 87, 0xFFFFFF);
        g.drawString(this.font, "§eСужение (сек):", rx, panelTop + 106, 0xFFFFFF);

        int phaseCenterX = rx + rw - 46 - 18 - 14;
        g.drawCenteredString(this.font, "§eФ" + selectedPhase, phaseCenterX, panelTop + 106, 0xFFFFFF);

        StringBuilder ts = new StringBuilder("§7Фазы: ");
        int showCount = Math.min(previewStages, 5);
        for (int i = 0; i < showCount; i++) {
            if (i > 0) ts.append(" ");
            ts.append(i + 1 == selectedPhase ? "§e" : "§a").append(i + 1).append(":").append(stageShrinkSecs[i]).append("с");
        }
        if (previewStages > showCount) ts.append(" §7...");
        g.drawString(this.font, ts.toString(), rx, panelTop + 121, 0xFFFFFF);

        g.drawString(this.font, "§fУрон 1-й фазы (HP/с):", rx, panelTop + 136, 0xFFFFFF);

        float curDmg = Math.max(0.1F, (float) parseD(dmgBox.getValue(), baseDmg));
        StringBuilder sb = new StringBuilder("§cУрон ×2: §f");
        for (int s = 0; s < Math.min(previewStages, 5); s++) {
            if (s > 0) sb.append("→");
            sb.append(String.format("%.1f", curDmg * (1 << s)));
        }
        g.drawString(this.font, sb.toString(), rx, panelTop + 156, 0xFFFFFF);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
