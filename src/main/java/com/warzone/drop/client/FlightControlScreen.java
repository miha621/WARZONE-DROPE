package com.warzone.drop.client;

import com.warzone.drop.data.DropManager;
import com.warzone.drop.data.GasZoneManager;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.StartDropC2SPacket;
import com.warzone.drop.network.StopDropC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.Random;

/**
 * Пульт управления высадкой и Тактический планшет C-130 (Warzone v2.9.4):
 * - Детализированная 160x160 спутниково-топографическая карта мира с 3D-рельефом, водой,
 *   изолиниями высот, секторной сеткой A1-D4, зумом (+/- и колёсико), контуром газовой зоны
 *   и анимированным маршрутом C-130!
 */
public class FlightControlScreen extends Screen {
    private final BlockPos centerPos;

    private int mapRadius = 350;
    private double startX, startZ;
    private double endX, endZ;
    private double altitudeY = 235;
    private float speedMps = 28.0F;
    private int targetMode = DropManager.TARGET_ALL;
    private boolean autoParachute = true;
    private boolean fullIntro = true;
    private int boardingSec = 10;

    private int panelLeft, panelTop, panelW, panelH;
    private int mapX, mapY, mapSize = 160;

    private EditBox radiusBox, altBox, speedBox, boardBox;
    private Button targetBtn, chuteBtn, introBtn;

    public FlightControlScreen(BlockPos centerPos) {
        super(Component.literal("План высадки — C-130 Warzone"));
        this.centerPos = centerPos;
        this.startX = centerPos.getX() - 220;
        this.startZ = centerPos.getZ() - 220;
        this.endX = centerPos.getX() + 220;
        this.endZ = centerPos.getZ() + 220;
    }

    @Override
    protected void init() {
        super.init();
        this.panelW = Math.min(468, this.width - 10);
        this.panelH = Math.min(268, this.height - 10);
        this.panelLeft = (this.width - this.panelW) / 2;
        this.panelTop = (this.height - this.panelH) / 2;

        this.mapX = this.panelLeft + 12;
        this.mapY = this.panelTop + 30;

        TacticalMapRenderer.rebuildTerrain(centerPos.getX(), centerPos.getZ(), mapRadius);

        // Кнопки масштабирования карты (+ / -) прямо в углу под картой
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> adjustZoom(0.75))
                .bounds(mapX + mapSize - 34, mapY + mapSize + 5, 16, 15).build());
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> adjustZoom(1.35))
                .bounds(mapX + mapSize - 16, mapY + mapSize + 5, 16, 15).build());

        int rx = this.mapX + this.mapSize + 12;
        int rw = this.panelLeft + this.panelW - 12 - rx;
        int halfW = (rw - 4) / 2;
        int fieldW = 72;

        // Пресеты траектории
        this.addRenderableWidget(Button.builder(Component.literal("С→Ю"), b -> setPreset(0, -1, 0, 1))
                .bounds(rx, panelTop + 28, halfW / 2 - 1, 16).build());
        this.addRenderableWidget(Button.builder(Component.literal("З→В"), b -> setPreset(-1, 0, 1, 0))
                .bounds(rx + halfW / 2 + 1, panelTop + 28, halfW / 2 - 1, 16).build());
        this.addRenderableWidget(Button.builder(Component.literal("СЗ→ЮВ"), b -> setPreset(-1, -1, 1, 1))
                .bounds(rx + halfW + 4, panelTop + 28, halfW / 2 - 1, 16).build());
        this.addRenderableWidget(Button.builder(Component.literal("Случ."), b -> setRandomTrajectory())
                .bounds(rx + halfW + halfW / 2 + 5, panelTop + 28, halfW / 2 - 1, 16).build());

        // Режим катсцены
        this.introBtn = this.addRenderableWidget(Button.builder(getIntroLabel(), b -> {
            fullIntro = !fullIntro;
            b.setMessage(getIntroLabel());
        }).bounds(rx, panelTop + 48, rw, 17).build());

        // Прямой ввод без ограничений
        this.radiusBox = createNumericBox(rx + rw - fieldW, panelTop + 70, fieldW, String.valueOf(mapRadius));
        this.radiusBox.setResponder(s -> {
            int val = parseIntSafe(s, mapRadius);
            if (val >= 20 && val != mapRadius) {
                mapRadius = val;
                TacticalMapRenderer.rebuildTerrain(centerPos.getX(), centerPos.getZ(), mapRadius);
            }
        });
        this.altBox = createNumericBox(rx + rw - fieldW, panelTop + 90, fieldW, String.valueOf((int) altitudeY));
        this.speedBox = createNumericBox(rx + rw - fieldW, panelTop + 110, fieldW, String.valueOf((int) speedMps));
        this.boardBox = createNumericBox(rx + rw - fieldW, panelTop + 130, fieldW, String.valueOf(boardingSec));

        // Участники + Авто-парашют
        this.targetBtn = this.addRenderableWidget(Button.builder(getTargetLabel(), b -> {
            targetMode = (targetMode + 1) % 3;
            b.setMessage(getTargetLabel());
        }).bounds(rx, panelTop + 154, halfW, 17).build());

        this.chuteBtn = this.addRenderableWidget(Button.builder(getChuteLabel(), b -> {
            autoParachute = !autoParachute;
            b.setMessage(getChuteLabel());
        }).bounds(rx + halfW + 4, panelTop + 154, halfW, 17).build());

        // Вкладки: Газовая зона + Команды + Лут/Магазины
        int thirdW = (rw - 6) / 3;
        this.addRenderableWidget(Button.builder(Component.literal("§2☢ Зона"), b ->
                Minecraft.getInstance().setScreen(new ZoneControlScreen(centerPos)))
                .bounds(rx, panelTop + 175, thirdW, 18).build());
        this.addRenderableWidget(Button.builder(Component.literal("§b★ Команды"), b ->
                Minecraft.getInstance().setScreen(new TeamControlScreen(centerPos)))
                .bounds(rx + thirdW + 3, panelTop + 175, thirdW, 18).build());
        this.addRenderableWidget(Button.builder(Component.literal("§6🛒 Лут/Маг"), b ->
                Minecraft.getInstance().setScreen(new LootControlScreen(centerPos)))
                .bounds(rx + (thirdW + 3) * 2, panelTop + 175, rw - (thirdW + 3) * 2, 18).build());

        // СТАРТ ИГРЫ
        this.addRenderableWidget(Button.builder(Component.literal("§a▶ СТАРТ ИГРЫ (ВЫСАДКА)"), b -> {
            readInputs();
            float speedBpt = Math.max(0.1F, speedMps / 20.0F);
            ModMessages.sendToServer(new StartDropC2SPacket(
                    startX, startZ, endX, endZ, altitudeY, speedBpt, targetMode, autoParachute, fullIntro, boardingSec));
            this.onClose();
        }).bounds(rx, panelTop + 198, rw, 22).build());

        // СТОП + Закрыть
        this.addRenderableWidget(Button.builder(Component.literal("§c■ Стоп"), b -> {
            ModMessages.sendToServer(new StopDropC2SPacket());
            this.onClose();
        }).bounds(rx, panelTop + 225, halfW, 18).build());
        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> this.onClose())
                .bounds(rx + halfW + 4, panelTop + 225, halfW, 18).build());
    }

    private void adjustZoom(double factor) {
        int next = Mth.clamp((int) Math.round(mapRadius * factor), 40, 4000);
        if (next != mapRadius) {
            mapRadius = next;
            radiusBox.setValue(String.valueOf(mapRadius));
            TacticalMapRenderer.rebuildTerrain(centerPos.getX(), centerPos.getZ(), mapRadius);
        }
    }

    private EditBox createNumericBox(int x, int y, int w, String initial) {
        EditBox box = new EditBox(this.font, x, y, w, 16, Component.literal(""));
        box.setMaxLength(10);
        box.setValue(initial);
        this.addRenderableWidget(box);
        return box;
    }

    private void readInputs() {
        mapRadius = Math.max(20, parseIntSafe(radiusBox.getValue(), mapRadius));
        altitudeY = parseDoubleSafe(altBox.getValue(), altitudeY);
        speedMps = Math.max(2.0F, (float) parseDoubleSafe(speedBox.getValue(), speedMps));
        boardingSec = Math.max(1, parseIntSafe(boardBox.getValue(), boardingSec));
    }

    private int parseIntSafe(String s, int fallback) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return fallback; }
    }

    private double parseDoubleSafe(String s, double fallback) {
        try { return Double.parseDouble(s.trim().replace(',', '.')); } catch (Exception e) { return fallback; }
    }

    private Component getIntroLabel() {
        return Component.literal(fullIntro ? "Катсцена: §aПогрузка+Бункер+C-130" : "Катсцена: §eСразу самолёт");
    }

    private Component getTargetLabel() {
        return switch (targetMode) {
            case DropManager.TARGET_NEARBY -> Component.literal("Рядом 100м");
            case DropManager.TARGET_SELF -> Component.literal("Только я");
            default -> Component.literal("Все игроки");
        };
    }

    private Component getChuteLabel() {
        return Component.literal("Парашют: " + (autoParachute ? "§aАВТО" : "§7РУЧН"));
    }

    private void setPreset(double sxDir, double szDir, double exDir, double ezDir) {
        readInputs();
        double dist = mapRadius * 0.78;
        double len = Math.hypot(sxDir, szDir);
        if (len > 0.01) { sxDir /= len; szDir /= len; exDir /= len; ezDir /= len; }
        this.startX = Math.round(centerPos.getX() + sxDir * dist);
        this.startZ = Math.round(centerPos.getZ() + szDir * dist);
        this.endX = Math.round(centerPos.getX() + exDir * dist);
        this.endZ = Math.round(centerPos.getZ() + ezDir * dist);
    }

    private void setRandomTrajectory() {
        readInputs();
        Random r = new Random();
        double angle = r.nextDouble() * Math.PI * 2.0;
        double offset = (r.nextDouble() - 0.5) * mapRadius * 0.45;
        double dx = Math.cos(angle), dz = Math.sin(angle);
        double dist = mapRadius * 0.80;
        this.startX = Math.round(centerPos.getX() - dz * offset - dx * dist);
        this.startZ = Math.round(centerPos.getZ() + dx * offset - dz * dist);
        this.endX = Math.round(centerPos.getX() - dz * offset + dx * dist);
        this.endZ = Math.round(centerPos.getZ() + dx * offset + dz * dist);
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
        if (mouseX >= mapX && mouseX <= mapX + mapSize && mouseY >= mapY && mouseY <= mapY + mapSize) {
            double wx = TacticalMapRenderer.pxToWorld(mouseX, centerPos.getX(), mapRadius, mapX, mapSize);
            double wz = TacticalMapRenderer.pxToWorld(mouseY, centerPos.getZ(), mapRadius, mapY, mapSize);
            if (button == 0) { startX = Math.round(wx); startZ = Math.round(wz); return true; }
            if (button == 1) { endX = Math.round(wx); endZ = Math.round(wz); return true; }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.fill(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH, 0xEE0B1214);
        g.renderOutline(panelLeft, panelTop, panelW, panelH, 0xFF42C872);
        g.fill(panelLeft + 1, panelTop + 1, panelLeft + panelW - 1, panelTop + 22, 0xFF14221C);
        g.drawCenteredString(this.font, "§a[WARZONE] §fПУЛЬТ И ПЛАНШЕТ ВЫСАДКИ C-130", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        // 1. Детализированная 160x160 спутниково-топографическая карта!
        TacticalMapRenderer.renderMapBaseAndOverlays(
                g, this.font, mapX, mapY, mapSize,
                centerPos.getX(), centerPos.getZ(), mapRadius,
                mouseX, mouseY, 0xFF42C872
        );

        // 2. Предпросмотр настроенной газовой зоны прямо поверх спутниковой карты высадки!
        double zCx = ClientDropState.zoneActive ? ClientDropState.zoneCenterX
                : (GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterX : centerPos.getX());
        double zCz = ClientDropState.zoneActive ? ClientDropState.zoneCenterZ
                : (GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterZ : centerPos.getZ());
        float zR = ClientDropState.zoneActive ? ClientDropState.zoneCurrentRadius : GasZoneManager.cfgStartRadius;
        float zFinalR = GasZoneManager.cfgFinalRadius;

        int zPxX = TacticalMapRenderer.worldToPx(zCx, centerPos.getX(), mapRadius, mapX, mapSize);
        int zPxY = TacticalMapRenderer.worldToPx(zCz, centerPos.getZ(), mapRadius, mapY, mapSize);
        float zRadPx = (float) ((zR / (mapRadius * 2.0)) * mapSize);
        if (zRadPx >= 3.0F && zRadPx <= mapSize * 1.4F) {
            TacticalMapRenderer.drawCircle(g, zPxX, zPxY, zRadPx, mapX, mapY, mapSize, 0xBB3AF06E, false, 1);
        }
        if (zFinalR > 1.0F) {
            float fRadPx = (float) ((zFinalR / (mapRadius * 2.0)) * mapSize);
            if (fRadPx >= 2.0F && fRadPx <= mapSize * 1.4F) {
                TacticalMapRenderer.drawCircle(g, zPxX, zPxY, fRadPx, mapX, mapY, mapSize, 0xBB38D8FF, true, 1);
            }
        }

        // 3. Траектория полёта C-130 + анимированный маркер самолёта + точки СТАРТ / ФИНИШ
        int sxPx = Mth.clamp(TacticalMapRenderer.worldToPx(startX, centerPos.getX(), mapRadius, mapX, mapSize), mapX + 3, mapX + mapSize - 4);
        int szPx = Mth.clamp(TacticalMapRenderer.worldToPx(startZ, centerPos.getZ(), mapRadius, mapY, mapSize), mapY + 3, mapY + mapSize - 4);
        int exPx = Mth.clamp(TacticalMapRenderer.worldToPx(endX, centerPos.getX(), mapRadius, mapX, mapSize), mapX + 3, mapX + mapSize - 4);
        int ezPx = Mth.clamp(TacticalMapRenderer.worldToPx(endZ, centerPos.getZ(), mapRadius, mapY, mapSize), mapY + 3, mapY + mapSize - 4);

        TacticalMapRenderer.drawLine(g, sxPx, szPx, exPx, ezPx, mapX, mapY, mapSize, 0xFFF5D038);
        // Точки направления вдоль маршрута
        for (int i = 1; i < 12; i++) {
            float t = i / 12.0F;
            int lx = (int) Mth.lerp(t, sxPx, exPx);
            int ly = (int) Mth.lerp(t, szPx, ezPx);
            if (TacticalMapRenderer.isInside(lx, ly, mapX, mapY, mapSize)) {
                g.fill(lx - 1, ly - 1, lx + 2, ly + 2, (i % 2 == 0) ? 0xFFF5D038 : 0xAA42E078);
            }
        }

        // Анимированная иконка транспортника C-130, летящего по маршруту!
        Minecraft mc = Minecraft.getInstance();
        float animT = mc.player != null ? (((mc.player.tickCount + partialTick) * 0.012F) % 1.0F) : 0.5F;
        int ax = (int) Mth.lerp(animT, sxPx, exPx);
        int ay = (int) Mth.lerp(animT, szPx, ezPx);
        if (TacticalMapRenderer.isInside(ax, ay, mapX, mapY, mapSize)) {
            g.fill(ax - 3, ay - 1, ax + 4, ay + 2, 0xFFFFFFFF);
            g.fill(ax - 1, ay - 3, ax + 2, ay + 4, 0xFFFFFFFF);
            g.fill(ax - 1, ay - 1, ax + 2, ay + 2, 0xFF38FF88);
        }

        // Маркеры START (зелёный) и END (красный)
        g.fill(sxPx - 3, szPx - 3, sxPx + 4, szPx + 4, 0xFF32F06A);
        g.renderOutline(sxPx - 3, szPx - 3, 7, 7, 0xFF0A160E);
        g.fill(exPx - 3, ezPx - 3, exPx + 4, ezPx + 4, 0xFFF04238);
        g.renderOutline(exPx - 3, ezPx - 3, 7, 7, 0xFF1A0A0A);

        double routeLen = Math.hypot(endX - startX, endZ - startZ);
        double curSpd = Math.max(1.0, parseDoubleSafe(speedBox.getValue(), speedMps));
        g.drawString(this.font, "§aЛКМ§7-Старт §cПКМ§7-Финиш", mapX, mapY + mapSize + 7, 0xFFFFFF);
        g.drawString(this.font, String.format("§7Маршрут: §e%.0f бл. §7(~%.0fс)", routeLen, routeLen / curSpd), mapX, mapY + mapSize + 21, 0xFFFFFF);
        g.drawString(this.font, "§7Колёсико / +/- : зум карты", mapX, mapY + mapSize + 33, 0x99AAAA);

        int rx = this.mapX + this.mapSize + 12;
        g.drawString(this.font, "§fРадиус карты (бл):", rx, panelTop + 74, 0xFFFFFF);
        g.drawString(this.font, "§fВысота полёта (Y):", rx, panelTop + 94, 0xFFFFFF);
        g.drawString(this.font, "§fСкорость (м/с):", rx, panelTop + 114, 0xFFFFFF);
        g.drawString(this.font, "§fПогрузка (сек):", rx, panelTop + 134, 0xFFFFFF);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
