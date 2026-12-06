package com.warzone.drop.client;

import com.warzone.drop.data.DropManager;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.StartDropC2SPacket;
import com.warzone.drop.network.StopDropC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

import java.util.Random;

/**
 * Пульт управления высадкой C-130 (Warzone v2.0.0):
 * - Живой радар мира (ЛКМ = старт, ПКМ = финиш) + пресеты траекторий.
 * - Выбор режима старта: ПОЛНАЯ КАТСЦЕНА (Погрузка -> Взлёт -> Ракета -> Зелёный газ -> C-130)
 *   или Быстрый вылет сразу из облаков.
 * - Таймер погрузки (5..30 сек), высота, скорость, участники, авто-парашют и быстрый переход к Генератору зоны.
 */
public class FlightControlScreen extends Screen {
    private static final int MAP_CELLS = 44;
    private static final int CELL_PX = 4;

    private final BlockPos centerPos;
    private final int[][] radarColors = new int[MAP_CELLS][MAP_CELLS];

    private int mapRadius = 320;
    private double startX, startZ;
    private double endX, endZ;
    private int altitudeY = 235;
    private float speedBpt = 1.4F;
    private int targetMode = DropManager.TARGET_ALL;
    private boolean autoParachute = true;
    private boolean fullIntro = true;
    private int boardingSec = 10;

    private int panelLeft, panelTop, panelW, panelH;
    private int mapX, mapY, mapSize;

    private Button altitudeBtn, speedBtn, targetBtn, chuteBtn, introBtn, boardBtn;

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
        this.panelW = Math.min(448, this.width - 14);
        this.panelH = Math.min(266, this.height - 14);
        this.panelLeft = (this.width - this.panelW) / 2;
        this.panelTop = (this.height - this.panelH) / 2;

        this.mapSize = MAP_CELLS * CELL_PX; // 176
        this.mapX = this.panelLeft + 12;
        this.mapY = this.panelTop + 32;

        scanTerrainRadar();

        int rx = this.mapX + this.mapSize + 12;
        int rw = this.panelLeft + this.panelW - 12 - rx;
        int halfW = (rw - 4) / 2;

        // Пресеты траектории
        this.addRenderableWidget(Button.builder(Component.literal("С -> Ю"), b -> setPreset(0, -1, 0, 1))
                .bounds(rx, panelTop + 30, halfW, 17).build());
        this.addRenderableWidget(Button.builder(Component.literal("З -> В"), b -> setPreset(-1, 0, 1, 0))
                .bounds(rx + halfW + 4, panelTop + 30, halfW, 17).build());
        this.addRenderableWidget(Button.builder(Component.literal("СЗ -> ЮВ"), b -> setPreset(-1, -1, 1, 1))
                .bounds(rx, panelTop + 50, halfW, 17).build());
        this.addRenderableWidget(Button.builder(Component.literal("Случайная"), b -> setRandomTrajectory())
                .bounds(rx + halfW + 4, panelTop + 50, halfW, 17).build());

        // Режим катсцены (Полная с взлётом/ракетой/газом vs Быстрая)
        this.introBtn = this.addRenderableWidget(Button.builder(getIntroLabel(), b -> {
            fullIntro = !fullIntro;
            b.setMessage(getIntroLabel());
        }).bounds(rx, panelTop + 72, rw, 17).build());

        // Таймер погрузки
        this.boardBtn = this.addRenderableWidget(Button.builder(getBoardLabel(), b -> {
            boardingSec = boardingSec >= 25 ? 5 : boardingSec + 5;
            b.setMessage(getBoardLabel());
        }).bounds(rx, panelTop + 92, rw, 17).build());

        // Высота
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> {
            altitudeY = Mth.clamp(altitudeY - 15, 130, 310);
            altitudeBtn.setMessage(Component.literal("Высота: Y=" + altitudeY));
        }).bounds(rx, panelTop + 112, 22, 17).build());
        this.altitudeBtn = this.addRenderableWidget(Button.builder(Component.literal("Высота: Y=" + altitudeY), b -> {})
                .bounds(rx + 24, panelTop + 112, rw - 48, 17).build());
        this.altitudeBtn.active = false;
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> {
            altitudeY = Mth.clamp(altitudeY + 15, 130, 310);
            altitudeBtn.setMessage(Component.literal("Высота: Y=" + altitudeY));
        }).bounds(rx + rw - 22, panelTop + 112, 22, 17).build());

        // Скорость
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> {
            speedBpt = Mth.clamp(Math.round((speedBpt - 0.2F) * 10.0F) / 10.0F, 0.8F, 3.0F);
            speedBtn.setMessage(Component.literal(String.format("Скорость: %.0f м/с", speedBpt * 20.0F)));
        }).bounds(rx, panelTop + 132, 22, 17).build());
        this.speedBtn = this.addRenderableWidget(Button.builder(Component.literal(String.format("Скорость: %.0f м/с", speedBpt * 20.0F)), b -> {})
                .bounds(rx + 24, panelTop + 132, rw - 48, 17).build());
        this.speedBtn.active = false;
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> {
            speedBpt = Mth.clamp(Math.round((speedBpt + 0.2F) * 10.0F) / 10.0F, 0.8F, 3.0F);
            speedBtn.setMessage(Component.literal(String.format("Скорость: %.0f м/с", speedBpt * 20.0F)));
        }).bounds(rx + rw - 22, panelTop + 132, 22, 17).build());

        // Участники + Авто-парашют
        this.targetBtn = this.addRenderableWidget(Button.builder(getTargetLabel(), b -> {
            targetMode = (targetMode + 1) % 3;
            b.setMessage(getTargetLabel());
        }).bounds(rx, panelTop + 152, halfW, 17).build());

        this.chuteBtn = this.addRenderableWidget(Button.builder(getChuteLabel(), b -> {
            autoParachute = !autoParachute;
            b.setMessage(getChuteLabel());
        }).bounds(rx + halfW + 4, panelTop + 152, halfW, 17).build());

        // Кнопка перехода к настройкам Генератора газовой зоны
        this.addRenderableWidget(Button.builder(Component.literal("§2☢ Настроить газовую зону"), b ->
                Minecraft.getInstance().setScreen(new ZoneControlScreen(centerPos)))
                .bounds(rx, panelTop + 174, rw, 18).build());

        // СТАРТ ВЫСАДКИ
        this.addRenderableWidget(Button.builder(Component.literal("§a▶ СТАРТ ВЫСАДКИ"), b -> {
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

        // Кнопка масштаба радара под картой
        this.addRenderableWidget(Button.builder(Component.literal("Радар: " + (mapRadius * 2) + "м"), b -> {
            mapRadius = (mapRadius == 240) ? 320 : (mapRadius == 320 ? 500 : 240);
            b.setMessage(Component.literal("Радар: " + (mapRadius * 2) + "м"));
            scanTerrainRadar();
        }).bounds(mapX, mapY + mapSize + 28, mapSize, 17).build());
    }

    private Component getIntroLabel() {
        return Component.literal(fullIntro ? "Катсцена: §aВзлёт+Ракета+Газ" : "Катсцена: §eСразу самолёт");
    }

    private Component getBoardLabel() {
        return Component.literal("Таймер погрузки: §e" + boardingSec + " сек");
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
        double dist = mapRadius * 0.72;
        double len = Math.hypot(sxDir, szDir);
        if (len > 0.01) { sxDir /= len; szDir /= len; exDir /= len; ezDir /= len; }
        this.startX = centerPos.getX() + sxDir * dist;
        this.startZ = centerPos.getZ() + szDir * dist;
        this.endX = centerPos.getX() + exDir * dist;
        this.endZ = centerPos.getZ() + ezDir * dist;
    }

    private void setRandomTrajectory() {
        Random r = new Random();
        double angle = r.nextDouble() * Math.PI * 2.0;
        double offset = (r.nextDouble() - 0.5) * mapRadius * 0.45;
        double dx = Math.cos(angle), dz = Math.sin(angle);
        double dist = mapRadius * 0.78;
        this.startX = centerPos.getX() - dz * offset - dx * dist;
        this.startZ = centerPos.getZ() + dx * offset - dz * dist;
        this.endX = centerPos.getX() - dz * offset + dx * dist;
        this.endZ = centerPos.getZ() + dx * offset + dz * dist;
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
        g.drawCenteredString(this.font, "§a[WARZONE] §fПУЛЬТ УПРАВЛЕНИЯ ВЫСАДКОЙ C-130", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        g.fill(mapX - 2, mapY - 2, mapX + mapSize + 2, mapY + mapSize + 2, 0xFF284836);
        for (int gz = 0; gz < MAP_CELLS; gz++) {
            for (int gx = 0; gx < MAP_CELLS; gx++) {
                g.fill(mapX + gx * CELL_PX, mapY + gz * CELL_PX, mapX + (gx + 1) * CELL_PX, mapY + (gz + 1) * CELL_PX, radarColors[gx][gz]);
            }
        }
        int gridCol = 0x4442E078;
        for (int i = 1; i < 4; i++) {
            int off = mapSize * i / 4;
            g.fill(mapX + off, mapY, mapX + off + 1, mapY + mapSize, gridCol);
            g.fill(mapX, mapY + off, mapX + mapSize, mapY + off + 1, gridCol);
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
        g.drawString(this.font, "§aЛКМ§7-Старт | §cПКМ§7-Финиш", mapX, mapY + mapSize + 5, 0xFFFFFF);
        g.drawString(this.font, String.format("§7Маршрут: §e%.0fм (~%.0fс)", routeLen, routeLen / Math.max(1.0, speedBpt * 20.0)), mapX, mapY + mapSize + 16, 0xFFFFFF);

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
