package com.warzone.drop.client;

import com.warzone.drop.data.DropManager;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Random;

/**
 * Пульт управления высадкой C-130 (Warzone v2.1.0):
 * - Прямой ввод ЛЮБЫХ чисел без ограничений по дистанции/радиусу, высоте, скорости и времени погрузки!
 * - Плюс живой радар карты (ЛКМ = Старт, ПКМ = Финиш) и пресеты траекторий.
 */
public class FlightControlScreen extends Screen {
    private static final int MAP_CELLS = 40;
    private static final int CELL_PX = 4;

    private final BlockPos centerPos;
    private final int[][] radarColors = new int[MAP_CELLS][MAP_CELLS];

    private int mapRadius = 350;
    private double startX, startZ;
    private double endX, endZ;
    private double altitudeY = 235;
    private float speedMps = 28.0F; // м/с (без потолка!)
    private int targetMode = DropManager.TARGET_ALL;
    private boolean autoParachute = true;
    private boolean fullIntro = true;
    private int boardingSec = 10;

    private int panelLeft, panelTop, panelW, panelH;
    private int mapX, mapY, mapSize;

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
        this.panelW = Math.min(460, this.width - 12);
        this.panelH = Math.min(266, this.height - 12);
        this.panelLeft = (this.width - this.panelW) / 2;
        this.panelTop = (this.height - this.panelH) / 2;

        this.mapSize = MAP_CELLS * CELL_PX; // 160
        this.mapX = this.panelLeft + 12;
        this.mapY = this.panelTop + 30;

        scanTerrainRadar();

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

        // Прямой ввод БЕЗ ОГРАНИЧЕНИЙ: Радиус карты/дистанции, Высота Y, Скорость (м/с), Погрузка (сек)
        this.radiusBox = createNumericBox(rx + rw - fieldW, panelTop + 70, fieldW, String.valueOf(mapRadius));
        this.radiusBox.setResponder(s -> {
            int val = parseIntSafe(s, mapRadius);
            if (val >= 20) {
                mapRadius = val;
                scanTerrainRadar();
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

        // Вкладки Командного компьютера: Газовая зона + Команды (1-10)
        this.addRenderableWidget(Button.builder(Component.literal("§2☢ Зона"), b ->
                Minecraft.getInstance().setScreen(new ZoneControlScreen(centerPos)))
                .bounds(rx, panelTop + 175, halfW, 18).build());
        this.addRenderableWidget(Button.builder(Component.literal("§b★ Команды"), b ->
                Minecraft.getInstance().setScreen(new TeamControlScreen(centerPos)))
                .bounds(rx + halfW + 4, panelTop + 175, halfW, 18).build());

        // СТАРТ ВЫСАДКИ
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

    private void scanTerrainRadar() {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        double step = (mapRadius * 2.0) / MAP_CELLS;
        for (int gz = 0; gz < MAP_CELLS; gz++) {
            for (int gx = 0; gx < MAP_CELLS; gx++) {
                int wx = (int) (centerPos.getX() - mapRadius + (gx + 0.5) * step);
                int wz = (int) (centerPos.getZ() - mapRadius + (gz + 0.5) * step);
                int color = 0xFF102018;
                if (level != null && level.hasChunk(wx >> 4, wz >> 4)) {
                    int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) - 1;
                    BlockPos bp = new BlockPos(wx, Math.max(level.getMinBuildHeight(), y), wz);
                    int rgb = level.getBlockState(bp).getMapColor(level, bp).col;
                    if (rgb != 0) {
                        int r = (int) (((rgb >> 16) & 0xFF) * 0.55 + 12);
                        int g = (int) (((rgb >> 8) & 0xFF) * 0.72 + 18);
                        int b = (int) ((rgb & 0xFF) * 0.58 + 14);
                        color = 0xFF000000 | (r << 16) | (g << 8) | b;
                    }
                }
                radarColors[gx][gz] = color;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseX >= mapX && mouseX <= mapX + mapSize && mouseY >= mapY && mouseY <= mapY + mapSize) {
            double wx = centerPos.getX() - mapRadius + ((mouseX - mapX) / mapSize) * (mapRadius * 2.0);
            double wz = centerPos.getZ() - mapRadius + ((mouseY - mapY) / mapSize) * (mapRadius * 2.0);
            if (button == 0) { startX = Math.round(wx); startZ = Math.round(wz); return true; }
            if (button == 1) { endX = Math.round(wx); endZ = Math.round(wz); return true; }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.fill(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH, 0xEE0C1214);
        g.renderOutline(panelLeft, panelTop, panelW, panelH, 0xFF42C872);
        g.fill(panelLeft + 1, panelTop + 1, panelLeft + panelW - 1, panelTop + 22, 0xFF14221C);
        g.drawCenteredString(this.font, "§a[WARZONE] §fПУЛЬТ ВЫСАДКИ C-130 (БЕЗ ОГРАНИЧЕНИЙ)", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        // Радар
        g.fill(mapX - 2, mapY - 2, mapX + mapSize + 2, mapY + mapSize + 2, 0xFF284836);
        for (int gz = 0; gz < MAP_CELLS; gz++) {
            for (int gx = 0; gx < MAP_CELLS; gx++) {
                g.fill(mapX + gx * CELL_PX, mapY + gz * CELL_PX, mapX + (gx + 1) * CELL_PX, mapY + (gz + 1) * CELL_PX, radarColors[gx][gz]);
            }
        }
        for (int i = 1; i < 4; i++) {
            int off = mapSize * i / 4;
            g.fill(mapX + off, mapY, mapX + off + 1, mapY + mapSize, 0x4442E078);
            g.fill(mapX, mapY + off, mapX + mapSize, mapY + off + 1, 0x4442E078);
        }

        int sxPx = worldToMapX(startX), szPx = worldToMapY(startZ);
        int exPx = worldToMapX(endX), ezPx = worldToMapY(endZ);
        for (int i = 0; i <= 26; i++) {
            float t = i / 26.0F;
            int lx = (int) Mth.lerp(t, sxPx, exPx);
            int ly = (int) Mth.lerp(t, szPx, ezPx);
            g.fill(lx - 1, ly - 1, lx + 2, ly + 2, (i % 2 == 0) ? 0xFFF5D038 : 0xAA42E078);
        }
        g.fill(mapX + mapSize / 2 - 2, mapY + mapSize / 2 - 2, mapX + mapSize / 2 + 3, mapY + mapSize / 2 + 3, 0xFFFFFFFF);
        g.fill(sxPx - 3, szPx - 3, sxPx + 4, szPx + 4, 0xFF32F06A);
        g.fill(exPx - 3, ezPx - 3, exPx + 4, ezPx + 4, 0xFFF04238);

        double routeLen = Math.hypot(endX - startX, endZ - startZ);
        double curSpd = Math.max(1.0, parseDoubleSafe(speedBox.getValue(), speedMps));
        g.drawString(this.font, "§aЛКМ§7-Старт | §cПКМ§7-Финиш", mapX, mapY + mapSize + 6, 0xFFFFFF);
        g.drawString(this.font, String.format("§7Маршрут: §e%.0f бл.", routeLen), mapX, mapY + mapSize + 18, 0xFFFFFF);
        g.drawString(this.font, String.format("§7Полёт: §e~%.0f сек.", routeLen / curSpd), mapX, mapY + mapSize + 30, 0xFFFFFF);
        g.drawString(this.font, "§7(вводите любые числа!)", mapX, mapY + mapSize + 44, 0xAAAAAA);

        // Подписи к полям ввода справа
        int rx = this.mapX + this.mapSize + 12;
        g.drawString(this.font, "§fРадиус карты (бл):", rx, panelTop + 74, 0xFFFFFF);
        g.drawString(this.font, "§fВысота полёта (Y):", rx, panelTop + 94, 0xFFFFFF);
        g.drawString(this.font, "§fСкорость (м/с):", rx, panelTop + 114, 0xFFFFFF);
        g.drawString(this.font, "§fПогрузка (сек):", rx, panelTop + 134, 0xFFFFFF);

        super.render(g, mouseX, mouseY, partialTick);
    }

    private int worldToMapX(double wx) {
        return mapX + (int) (Mth.clamp((wx - (centerPos.getX() - mapRadius)) / (mapRadius * 2.0), 0.02, 0.98) * mapSize);
    }

    private int worldToMapY(double wz) {
        return mapY + (int) (Mth.clamp((wz - (centerPos.getZ() - mapRadius)) / (mapRadius * 2.0), 0.02, 0.98) * mapSize);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
