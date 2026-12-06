package com.warzone.drop.client;

import com.warzone.drop.data.GasZoneManager;
import com.warzone.drop.network.ConfigureZoneC2SPacket;
import com.warzone.drop.network.ModMessages;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Генератор газовой зоны (Warzone v2.1.0):
 * Прямой ввод ЛЮБЫХ чисел без ограничений по радиусу, координатам, времени ожидания/сужения и урону!
 */
public class ZoneControlScreen extends Screen {
    private final BlockPos origin;
    private double centerX, centerZ;
    private float startRadius;
    private int totalStages;
    private int waitSec;
    private int shrinkSec;
    private float baseDmg;

    private int panelLeft, panelTop, panelW, panelH;
    private int mapX, mapY, mapSize = 152;
    private EditBox cxBox, czBox, radiusBox, stagesBox, waitBox, shrinkBox, dmgBox;

    public ZoneControlScreen(BlockPos origin) {
        super(Component.literal("Генератор газовой зоны"));
        this.origin = origin;
        this.centerX = (GasZoneManager.cfgCenterX == 0.0 && GasZoneManager.cfgCenterZ == 0.0) ? origin.getX() : GasZoneManager.cfgCenterX;
        this.centerZ = (GasZoneManager.cfgCenterX == 0.0 && GasZoneManager.cfgCenterZ == 0.0) ? origin.getZ() : GasZoneManager.cfgCenterZ;
        this.startRadius = GasZoneManager.cfgStartRadius;
        this.totalStages = GasZoneManager.cfgTotalStages;
        this.waitSec = GasZoneManager.cfgWaitSeconds;
        this.shrinkSec = GasZoneManager.cfgShrinkSeconds;
        this.baseDmg = GasZoneManager.cfgBaseDamage;
    }

    @Override
    protected void init() {
        super.init();
        panelW = Math.min(454, this.width - 12);
        panelH = Math.min(266, this.height - 12);
        panelLeft = (this.width - panelW) / 2;
        panelTop = (this.height - panelH) / 2;

        mapX = panelLeft + 12;
        mapY = panelTop + 30;

        int rx = mapX + mapSize + 12;
        int rw = panelLeft + panelW - 12 - rx;
        int halfW = (rw - 4) / 2;
        int fieldW = 74;

        // Поля центра X и Z под картой
        this.cxBox = makeBox(mapX + 18, mapY + mapSize + 6, 54, String.valueOf((int) centerX));
        this.czBox = makeBox(mapX + 94, mapY + mapSize + 6, 54, String.valueOf((int) centerZ));

        this.addRenderableWidget(Button.builder(Component.literal("Центр = моя позиция"), b -> {
            centerX = origin.getX();
            centerZ = origin.getZ();
            cxBox.setValue(String.valueOf((int) centerX));
            czBox.setValue(String.valueOf((int) centerZ));
        }).bounds(mapX, mapY + mapSize + 28, mapSize, 18).build());

        // Правая колонка: прямой ввод ВСЕХ параметров без ограничений!
        this.radiusBox = makeBox(rx + rw - fieldW, panelTop + 30, fieldW, String.valueOf((int) startRadius));
        this.stagesBox = makeBox(rx + rw - fieldW, panelTop + 50, fieldW, String.valueOf(totalStages));
        this.waitBox   = makeBox(rx + rw - fieldW, panelTop + 70, fieldW, String.valueOf(waitSec));
        this.shrinkBox = makeBox(rx + rw - fieldW, panelTop + 90, fieldW, String.valueOf(shrinkSec));
        this.dmgBox    = makeBox(rx + rw - fieldW, panelTop + 110, fieldW, String.valueOf(baseDmg));

        this.addRenderableWidget(Button.builder(Component.literal("§eСохранить для ракеты"), b -> {
            sendPacket(0);
            this.onClose();
        }).bounds(rx, panelTop + 158, rw, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("§a▶ ЗАПУСТИТЬ ГАЗОВУЮ ЗОНУ"), b -> {
            sendPacket(1);
            this.onClose();
        }).bounds(rx, panelTop + 182, rw, 22).build());

        this.addRenderableWidget(Button.builder(Component.literal("§c■ Остановить"), b -> {
            sendPacket(2);
            this.onClose();
        }).bounds(rx, panelTop + 210, halfW, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> this.onClose())
                .bounds(rx + halfW + 4, panelTop + 210, halfW, 18).build());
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
        totalStages = Mth.clamp(parseI(stagesBox.getValue(), totalStages), 1, 30);
        waitSec = Math.max(1, parseI(waitBox.getValue(), waitSec));
        shrinkSec = Math.max(1, parseI(shrinkBox.getValue(), shrinkSec));
        baseDmg = Math.max(0.1F, (float) parseD(dmgBox.getValue(), baseDmg));
    }

    private int parseI(String s, int fb) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return fb; } }
    private double parseD(String s, double fb) { try { return Double.parseDouble(s.trim().replace(',', '.')); } catch (Exception e) { return fb; } }

    private void sendPacket(int mode) {
        readAllFields();
        GasZoneManager.updateConfig(centerX, centerZ, startRadius, totalStages, waitSec, shrinkSec, baseDmg);
        ModMessages.sendToServer(new ConfigureZoneC2SPacket(
                centerX, centerZ, startRadius, totalStages, waitSec, shrinkSec, baseDmg, mode));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= mapX && mouseX <= mapX + mapSize && mouseY >= mapY && mouseY <= mapY + mapSize) {
            float curR = Math.max(50.0F, (float) parseD(radiusBox.getValue(), startRadius));
            double span = curR * 2.5;
            double normX = (mouseX - mapX) / mapSize - 0.5;
            double normZ = (mouseY - mapY) / mapSize - 0.5;
            centerX = Math.round(origin.getX() + normX * span);
            centerZ = Math.round(origin.getZ() + normZ * span);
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
        g.drawCenteredString(this.font, "§a☢ ГЕНЕРАТОР ГАЗОВОЙ ЗОНЫ (БЕЗ ОГРАНИЧЕНИЙ)", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        g.fill(mapX, mapY, mapX + mapSize, mapY + mapSize, 0xFF0E1E12);
        g.renderOutline(mapX, mapY, mapSize, mapSize, 0xFF38A854);

        int previewStages = Mth.clamp(parseI(stagesBox.getValue(), totalStages), 1, 12);
        int cxPx = mapX + mapSize / 2;
        int cyPx = mapY + mapSize / 2;
        for (int s = 0; s < previewStages; s++) {
            float frac = (float) (previewStages - s) / previewStages;
            int radPx = Math.max(5, (int) (mapSize * 0.44F * frac));
            drawCircleDots(g, cxPx, cyPx, radPx, (s == 0) ? 0xFF38F068 : 0xAAEAD842);
        }
        g.fill(cxPx - 2, cyPx - 2, cxPx + 3, cyPx + 3, 0xFFFFFFFF);

        g.drawString(this.font, "§7X:", mapX + 4, mapY + mapSize + 10, 0xFFFFFF);
        g.drawString(this.font, "§7Z:", mapX + 80, mapY + mapSize + 10, 0xFFFFFF);
        g.drawString(this.font, "§7(вводите любые числа!)", mapX, mapY + mapSize + 52, 0xAAAAAA);

        int rx = mapX + mapSize + 12;
        g.drawString(this.font, "§fСтартовый радиус (м):", rx, panelTop + 34, 0xFFFFFF);
        g.drawString(this.font, "§fСтадий сужения (1-30):", rx, panelTop + 54, 0xFFFFFF);
        g.drawString(this.font, "§fОжидание (сек):", rx, panelTop + 74, 0xFFFFFF);
        g.drawString(this.font, "§fВремя сужения (сек):", rx, panelTop + 94, 0xFFFFFF);
        g.drawString(this.font, "§fУрон 1-й стадии (HP/с):", rx, panelTop + 114, 0xFFFFFF);

        float curDmg = Math.max(0.1F, (float) parseD(dmgBox.getValue(), baseDmg));
        StringBuilder sb = new StringBuilder("§cУрон ×2: §f");
        for (int s = 0; s < Math.min(previewStages, 5); s++) {
            if (s > 0) sb.append("→");
            sb.append(String.format("%.1f", curDmg * (1 << s)));
        }
        g.drawString(this.font, sb.toString(), rx, panelTop + 136, 0xFFFFFF);

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawCircleDots(GuiGraphics g, int cx, int cy, int r, int col) {
        int pts = Math.max(24, r * 2);
        for (int i = 0; i < pts; i++) {
            double a = 2.0 * Math.PI * i / pts;
            int x = cx + (int) Math.round(Math.cos(a) * r);
            int y = cy + (int) Math.round(Math.sin(a) * r);
            if (x >= mapX && x < mapX + mapSize && y >= mapY && y < mapY + mapSize) {
                g.fill(x, y, x + 1, y + 1, col);
            }
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
