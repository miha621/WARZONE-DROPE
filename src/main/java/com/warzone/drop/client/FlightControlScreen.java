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
 * Тактическая панель управления высадкой C-130 (Warzone):
 * - Слева: живой радар-карта мира вокруг вас (ЛКМ = точка старта, ПКМ = точка финиша).
 * - Справа: быстрые пресеты траекторий, длина маршрута, высота полёта, скорость,
 *   выбор участников, авто-парашют и кнопка [СТАРТ ВЫСАДКИ].
 */
public class FlightControlScreen extends Screen {
    private static final int MAP_CELLS = 44; // 44x44 сетка сканирования карты
    private static final int CELL_PX = 4;    // 176x176 пикселей радар

    private final BlockPos centerPos;
    private final int[][] radarColors = new int[MAP_CELLS][MAP_CELLS];

    private int mapRadius = 320; // Радиус отображаемой области в блоках
    private double startX, startZ;
    private double endX, endZ;
    private int altitudeY = 235;
    private float speedBpt = 1.4F; // блоков/тик (28 м/с)
    private int targetMode = DropManager.TARGET_ALL;
    private boolean autoParachute = true;

    private int panelLeft, panelTop, panelW, panelH;
    private int mapX, mapY, mapSize;

    private Button altitudeBtn;
    private Button speedBtn;
    private Button targetBtn;
    private Button chuteBtn;
    private Button radiusBtn;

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

        this.panelW = Math.min(430, this.width - 16);
        this.panelH = Math.min(256, this.height - 16);
        this.panelLeft = (this.width - this.panelW) / 2;
        this.panelTop = (this.height - this.panelH) / 2;

        this.mapSize = MAP_CELLS * CELL_PX; // 176
        this.mapX = this.panelLeft + 14;
        this.mapY = this.panelTop + 34;

        scanTerrainRadar();

        int rx = this.mapX + this.mapSize + 14;
        int rw = this.panelLeft + this.panelW - 14 - rx;
        int halfW = (rw - 4) / 2;

        // Строка 1: Пресеты траектории (С->Ю, З->В)
        this.addRenderableWidget(Button.builder(Component.literal("С -> Ю"), b -> setPreset(0, -1, 0, 1))
                .bounds(rx, this.panelTop + 34, halfW, 18).build());
        this.addRenderableWidget(Button.builder(Component.literal("З -> В"), b -> setPreset(-1, 0, 1, 0))
                .bounds(rx + halfW + 4, this.panelTop + 34, halfW, 18).build());

        // Строка 2: Диагонали + Случайная траектория
        this.addRenderableWidget(Button.builder(Component.literal("СЗ -> ЮВ"), b -> setPreset(-1, -1, 1, 1))
                .bounds(rx, this.panelTop + 56, halfW, 18).build());
        this.addRenderableWidget(Button.builder(Component.literal("Случайная"), b -> setRandomTrajectory())
                .bounds(rx + halfW + 4, this.panelTop + 56, halfW, 18).build());

        // Строка 3: Масштаб карты / длина траектории
        this.radiusBtn = this.addRenderableWidget(Button.builder(getRadiusLabel(), b -> {
            if (mapRadius == 240) mapRadius = 320;
            else if (mapRadius == 320) mapRadius = 500;
            else mapRadius = 240;
            b.setMessage(getRadiusLabel());
            scanTerrainRadar();
        }).bounds(rx, this.panelTop + 80, rw, 18).build());

        // Строка 4: Высота полёта (- / знач / +)
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> changeAltitude(-15))
                .bounds(rx, this.panelTop + 102, 22, 18).build());
        this.altitudeBtn = this.addRenderableWidget(Button.builder(getAltitudeLabel(), b -> {})
                .bounds(rx + 24, this.panelTop + 102, rw - 48, 18).build());
        this.altitudeBtn.active = false;
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> changeAltitude(15))
                .bounds(rx + rw - 22, this.panelTop + 102, 22, 18).build());

        // Строка 5: Скорость самолёта (- / знач / +)
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> changeSpeed(-0.2F))
                .bounds(rx, this.panelTop + 124, 22, 18).build());
        this.speedBtn = this.addRenderableWidget(Button.builder(getSpeedLabel(), b -> {})
                .bounds(rx + 24, this.panelTop + 124, rw - 48, 18).build());
        this.speedBtn.active = false;
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> changeSpeed(0.2F))
                .bounds(rx + rw - 22, this.panelTop + 124, 22, 18).build());

        // Строка 6: Участники высадки
        this.targetBtn = this.addRenderableWidget(Button.builder(getTargetLabel(), b -> {
            targetMode = (targetMode + 1) % 3;
            b.setMessage(getTargetLabel());
        }).bounds(rx, this.panelTop + 148, rw, 18).build());

        // Строка 7: Авто-парашют
        this.chuteBtn = this.addRenderableWidget(Button.builder(getChuteLabel(), b -> {
            autoParachute = !autoParachute;
            b.setMessage(getChuteLabel());
        }).bounds(rx, this.panelTop + 170, rw, 18).build());

        // Главная кнопка СТАРТ ВЫСАДКИ + СТОП
        this.addRenderableWidget(Button.builder(Component.literal("§a▶ СТАРТ ВЫСАДКИ"), b -> {
            ModMessages.sendToServer(new StartDropC2SPacket(
                    startX, startZ, endX, endZ, altitudeY, speedBpt, targetMode, autoParachute));
            this.onClose();
        }).bounds(rx, this.panelTop + 198, rw, 22).build());

        this.addRenderableWidget(Button.builder(Component.literal("§c■ Остановить борт"), b -> {
            ModMessages.sendToServer(new StopDropC2SPacket());
            this.onClose();
        }).bounds(rx, this.panelTop + 224, halfW, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> this.onClose())
                .bounds(rx + halfW + 4, this.panelTop + 224, halfW, 18).build());
    }

    private void setPreset(double sxDir, double szDir, double exDir, double ezDir) {
        double dist = mapRadius * 0.72;
        double len = Math.hypot(sxDir, szDir);
        if (len > 0.01) {
            sxDir /= len; szDir /= len;
            exDir /= len; ezDir /= len;
        }
        this.startX = centerPos.getX() + sxDir * dist;
        this.startZ = centerPos.getZ() + szDir * dist;
        this.endX = centerPos.getX() + exDir * dist;
        this.endZ = centerPos.getZ() + ezDir * dist;
    }

    private void setRandomTrajectory() {
        Random r = new Random();
        double angle = r.nextDouble() * Math.PI * 2.0;
        double offset = (r.nextDouble() - 0.5) * mapRadius * 0.45;
        double dx = Math.cos(angle);
        double dz = Math.sin(angle);
        double px = -dz * offset;
        double pz = dx * offset;
        double dist = mapRadius * 0.78;
        this.startX = centerPos.getX() + px - dx * dist;
        this.startZ = centerPos.getZ() + pz - dz * dist;
        this.endX = centerPos.getX() + px + dx * dist;
        this.endZ = centerPos.getZ() + pz + dz * dist;
    }

    private void changeAltitude(int delta) {
        this.altitudeY = Mth.clamp(this.altitudeY + delta, 130, 310);
        this.altitudeBtn.setMessage(getAltitudeLabel());
    }

    private void changeSpeed(float delta) {
        this.speedBpt = Mth.clamp(Math.round((this.speedBpt + delta) * 10.0F) / 10.0F, 0.8F, 3.0F);
        this.speedBtn.setMessage(getSpeedLabel());
    }

    private Component getRadiusLabel() {
        return Component.literal("Зона радара: " + (mapRadius * 2) + "x" + (mapRadius * 2));
    }

    private Component getAltitudeLabel() {
        return Component.literal("Высота: Y=" + altitudeY);
    }

    private Component getSpeedLabel() {
        return Component.literal(String.format("Скорость: %.0f м/с", speedBpt * 20.0F));
    }

    private Component getTargetLabel() {
        return switch (targetMode) {
            case DropManager.TARGET_NEARBY -> Component.literal("Игроки: Рядом (100м)");
            case DropManager.TARGET_SELF -> Component.literal("Игроки: Только я");
            default -> Component.literal("Игроки: Все в мире");
        };
    }

    private Component getChuteLabel() {
        return Component.literal("Авто-парашют: " + (autoParachute ? "§aВКЛ" : "§7ВЫКЛ"));
    }

    private void scanTerrainRadar() {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        double step = (mapRadius * 2.0) / MAP_CELLS;

        for (int gz = 0; gz < MAP_CELLS; gz++) {
            for (int gx = 0; gx < MAP_CELLS; gx++) {
                int wx = (int) (centerPos.getX() - mapRadius + (gx + 0.5) * step);
                int wz = (int) (centerPos.getZ() - mapRadius + (gz + 0.5) * step);

                int color = 0xFF102018; // Незагруженный сектор — тёмно-зелёный радар
                if (level != null && level.hasChunk(wx >> 4, wz >> 4)) {
                    int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) - 1;
                    BlockPos bp = new BlockPos(wx, Math.max(level.getMinBuildHeight(), y), wz);
                    MapColor mcCol = level.getBlockState(bp).getMapColor(level, bp);
                    int rgb = mcCol.col;
                    if (rgb != 0) {
                        // Придаём карте тактический военный оттенок радара
                        int r = ((rgb >> 16) & 0xFF);
                        int g = ((rgb >> 8) & 0xFF);
                        int b = (rgb & 0xFF);
                        r = (int) (r * 0.55 + 12);
                        g = (int) (g * 0.72 + 18);
                        b = (int) (b * 0.58 + 14);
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
            double nx = (mouseX - mapX) / mapSize; // 0..1
            double nz = (mouseY - mapY) / mapSize;
            double wx = centerPos.getX() - mapRadius + nx * (mapRadius * 2.0);
            double wz = centerPos.getZ() - mapRadius + nz * (mapRadius * 2.0);

            if (button == 0) {
                this.startX = Math.round(wx);
                this.startZ = Math.round(wz);
                return true;
            } else if (button == 1) {
                this.endX = Math.round(wx);
                this.endZ = Math.round(wz);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);

        // Корпус тактической консоли
        g.fill(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH, 0xEE0C1214);
        g.renderOutline(panelLeft, panelTop, panelW, panelH, 0xFF42C872);
        g.fill(panelLeft + 1, panelTop + 1, panelLeft + panelW - 1, panelTop + 24, 0xFF14221C);

        g.drawCenteredString(this.font, "§a[WARZONE] §fПУЛЬТ УПРАВЛЕНИЯ ВЫСАДКОЙ C-130",
                panelLeft + panelW / 2, panelTop + 8, 0xFFFFFF);

        // Отрисовка тактической карты-радара
        g.fill(mapX - 2, mapY - 2, mapX + mapSize + 2, mapY + mapSize + 2, 0xFF284836);
        for (int gz = 0; gz < MAP_CELLS; gz++) {
            for (int gx = 0; gx < MAP_CELLS; gx++) {
                int px = mapX + gx * CELL_PX;
                int py = mapY + gz * CELL_PX;
                g.fill(px, py, px + CELL_PX, py + CELL_PX, radarColors[gx][gz]);
            }
        }

        // Тактическая сетка радара и стороны света
        int gridCol = 0x4442E078;
        for (int i = 1; i < 4; i++) {
            int off = mapSize * i / 4;
            g.fill(mapX + off, mapY, mapX + off + 1, mapY + mapSize, gridCol);
            g.fill(mapX, mapY + off, mapX + mapSize, mapY + off + 1, gridCol);
        }
        g.drawCenteredString(this.font, "§aС", mapX + mapSize / 2, mapY + 3, 0xFFFFFF);
        g.drawCenteredString(this.font, "§aЮ", mapX + mapSize / 2, mapY + mapSize - 11, 0xFFFFFF);
        g.drawString(this.font, "§aЗ", mapX + 4, mapY + mapSize / 2 - 4, 0xFFFFFF);
        g.drawString(this.font, "§aВ", mapX + mapSize - 10, mapY + mapSize / 2 - 4, 0xFFFFFF);

        // Линия выбранной траектории полёта (пунктир + точки старта/финиша)
        int sxPx = worldToMapX(startX);
        int szPx = worldToMapY(startZ);
        int exPx = worldToMapX(endX);
        int ezPx = worldToMapY(endZ);

        int steps = 28;
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            int lx = (int) Mth.lerp(t, sxPx, exPx);
            int ly = (int) Mth.lerp(t, szPx, ezPx);
            int dotCol = (i % 2 == 0) ? 0xFFF5D038 : 0xAA42E078;
            g.fill(lx - 1, ly - 1, lx + 2, ly + 2, dotCol);
        }

        // Маркер игрока в центре радара
        int cx = mapX + mapSize / 2;
        int cy = mapY + mapSize / 2;
        g.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFFFFFFF);

        // Маркер Старта (зелёный) и Финиша (красный)
        g.fill(sxPx - 3, szPx - 3, sxPx + 4, szPx + 4, 0xFF32F06A);
        g.drawString(this.font, "§aS", sxPx + 5, szPx - 4, 0xFFFFFF);
        g.fill(exPx - 3, ezPx - 3, exPx + 4, ezPx + 4, 0xFFF04238);
        g.drawString(this.font, "§cE", exPx + 5, ezPx - 4, 0xFFFFFF);

        // Подсказки под радаром
        double routeLen = Math.hypot(endX - startX, endZ - startZ);
        g.drawString(this.font, "§aЛКМ§7 — Старт  |  §cПКМ§7 — Финиш", mapX, mapY + mapSize + 6, 0xFFFFFF);
        g.drawString(this.font, String.format("§7Длина маршрута: §e%.0f бл. §7(~%.0fс)",
                routeLen, routeLen / Math.max(1.0, speedBpt * 20.0)), mapX, mapY + mapSize + 18, 0xFFFFFF);

        super.render(g, mouseX, mouseY, partialTick);
    }

    private int worldToMapX(double wx) {
        double norm = (wx - (centerPos.getX() - mapRadius)) / (mapRadius * 2.0);
        return mapX + (int) (Mth.clamp(norm, 0.02, 0.98) * mapSize);
    }

    private int worldToMapY(double wz) {
        double norm = (wz - (centerPos.getZ() - mapRadius)) / (mapRadius * 2.0);
        return mapY + (int) (Mth.clamp(norm, 0.02, 0.98) * mapSize);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
