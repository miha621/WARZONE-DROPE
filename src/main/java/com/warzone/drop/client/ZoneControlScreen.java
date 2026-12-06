package com.warzone.drop.client;

import com.warzone.drop.data.GasZoneManager;
import com.warzone.drop.network.ConfigureZoneC2SPacket;
import com.warzone.drop.network.ModMessages;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Экран настройки Генератора газовой зоны:
 * - Выбор центра зоны (кликом на радаре), стартового радиуса, кол-ва стадий (2..6),
 *   времени ожидания, времени сужения и базового урона (с предпросмотром удвоения x2!).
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
    private int mapX, mapY, mapSize = 160;
    private Button radiusBtn, stagesBtn, waitBtn, shrinkBtn, dmgBtn;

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
        panelW = Math.min(430, this.width - 14);
        panelH = Math.min(252, this.height - 14);
        panelLeft = (this.width - panelW) / 2;
        panelTop = (this.height - panelH) / 2;

        mapX = panelLeft + 14;
        mapY = panelTop + 34;

        int rx = mapX + mapSize + 14;
        int rw = panelLeft + panelW - 14 - rx;
        int halfW = (rw - 4) / 2;

        // Стартовый радиус
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> {
            startRadius = Mth.clamp(startRadius - 30.0F, 60.0F, 600.0F);
            radiusBtn.setMessage(Component.literal("Радиус: " + (int) startRadius + "м"));
        }).bounds(rx, panelTop + 34, 22, 18).build());
        this.radiusBtn = this.addRenderableWidget(Button.builder(Component.literal("Радиус: " + (int) startRadius + "м"), b -> {})
                .bounds(rx + 24, panelTop + 34, rw - 48, 18).build());
        this.radiusBtn.active = false;
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> {
            startRadius = Mth.clamp(startRadius + 30.0F, 60.0F, 600.0F);
            radiusBtn.setMessage(Component.literal("Радиус: " + (int) startRadius + "м"));
        }).bounds(rx + rw - 22, panelTop + 34, 22, 18).build());

        // Стадии сужения
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> {
            totalStages = Mth.clamp(totalStages - 1, 2, 6);
            stagesBtn.setMessage(Component.literal("Стадий сужения: " + totalStages));
        }).bounds(rx, panelTop + 56, 22, 18).build());
        this.stagesBtn = this.addRenderableWidget(Button.builder(Component.literal("Стадий сужения: " + totalStages), b -> {})
                .bounds(rx + 24, panelTop + 56, rw - 48, 18).build());
        this.stagesBtn.active = false;
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> {
            totalStages = Mth.clamp(totalStages + 1, 2, 6);
            stagesBtn.setMessage(Component.literal("Стадий сужения: " + totalStages));
        }).bounds(rx + rw - 22, panelTop + 56, 22, 18).build());

        // Время ожидания
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> {
            waitSec = Mth.clamp(waitSec - 5, 10, 180);
            waitBtn.setMessage(Component.literal("Ожидание: " + waitSec + "с"));
        }).bounds(rx, panelTop + 78, 22, 18).build());
        this.waitBtn = this.addRenderableWidget(Button.builder(Component.literal("Ожидание: " + waitSec + "с"), b -> {})
                .bounds(rx + 24, panelTop + 78, rw - 48, 18).build());
        this.waitBtn.active = false;
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> {
            waitSec = Mth.clamp(waitSec + 5, 10, 180);
            waitBtn.setMessage(Component.literal("Ожидание: " + waitSec + "с"));
        }).bounds(rx + rw - 22, panelTop + 78, 22, 18).build());

        // Время сужения
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> {
            shrinkSec = Mth.clamp(shrinkSec - 5, 10, 120);
            shrinkBtn.setMessage(Component.literal("Сужение: " + shrinkSec + "с"));
        }).bounds(rx, panelTop + 100, 22, 18).build());
        this.shrinkBtn = this.addRenderableWidget(Button.builder(Component.literal("Сужение: " + shrinkSec + "с"), b -> {})
                .bounds(rx + 24, panelTop + 100, rw - 48, 18).build());
        this.shrinkBtn.active = false;
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> {
            shrinkSec = Mth.clamp(shrinkSec + 5, 10, 120);
            shrinkBtn.setMessage(Component.literal("Сужение: " + shrinkSec + "с"));
        }).bounds(rx + rw - 22, panelTop + 100, 22, 18).build());

        // Базовый урон (удваивается x2 на каждой стадии!)
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> {
            baseDmg = Mth.clamp(Math.round((baseDmg - 0.5F) * 10.0F) / 10.0F, 0.5F, 4.0F);
            dmgBtn.setMessage(Component.literal(String.format("Урон 1 ст: %.1f HP/с", baseDmg)));
        }).bounds(rx, panelTop + 122, 22, 18).build());
        this.dmgBtn = this.addRenderableWidget(Button.builder(Component.literal(String.format("Урон 1 ст: %.1f HP/с", baseDmg)), b -> {})
                .bounds(rx + 24, panelTop + 122, rw - 48, 18).build());
        this.dmgBtn.active = false;
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> {
            baseDmg = Mth.clamp(Math.round((baseDmg + 0.5F) * 10.0F) / 10.0F, 0.5F, 4.0F);
            dmgBtn.setMessage(Component.literal(String.format("Урон 1 ст: %.1f HP/с", baseDmg)));
        }).bounds(rx + rw - 22, panelTop + 122, 22, 18).build());

        // Сохранить (для автостарта после ракеты)
        this.addRenderableWidget(Button.builder(Component.literal("§eСохранить для ракеты"), b -> {
            sendPacket(0);
            this.onClose();
        }).bounds(rx, panelTop + 168, rw, 18).build());

        // Запустить зону прямо сейчас
        this.addRenderableWidget(Button.builder(Component.literal("§a▶ ЗАПУСТИТЬ ГАЗОВУЮ ЗОНУ"), b -> {
            sendPacket(1);
            this.onClose();
        }).bounds(rx, panelTop + 190, rw, 22).build());

        // Остановить зону + Закрыть
        this.addRenderableWidget(Button.builder(Component.literal("§c■ Остановить"), b -> {
            sendPacket(2);
            this.onClose();
        }).bounds(rx, panelTop + 218, halfW, 18).build());
        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> this.onClose())
                .bounds(rx + halfW + 4, panelTop + 218, halfW, 18).build());

        // Кнопка центрирования на себе
        this.addRenderableWidget(Button.builder(Component.literal("Центр = моя позиция"), b -> {
            centerX = origin.getX();
            centerZ = origin.getZ();
        }).bounds(mapX, mapY + mapSize + 24, mapSize, 18).build());
    }

    private void sendPacket(int mode) {
        GasZoneManager.updateConfig(centerX, centerZ, startRadius, totalStages, waitSec, shrinkSec, baseDmg);
        ModMessages.sendToServer(new ConfigureZoneC2SPacket(
                centerX, centerZ, startRadius, totalStages, waitSec, shrinkSec, baseDmg, mode));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= mapX && mouseX <= mapX + mapSize && mouseY >= mapY && mouseY <= mapY + mapSize) {
            double normX = (mouseX - mapX) / mapSize - 0.5;
            double normZ = (mouseY - mapY) / mapSize - 0.5;
            centerX = Math.round(origin.getX() + normX * 600.0);
            centerZ = Math.round(origin.getZ() + normZ * 600.0);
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
        g.drawCenteredString(this.font, "§a☢ ГЕНЕРАТОР ГАЗОВОЙ ЗОНЫ (УРОН ×2 НА СТАДИЮ)", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        // Схема кругов сужения слева
        g.fill(mapX, mapY, mapX + mapSize, mapY + mapSize, 0xFF0E1E12);
        g.renderOutline(mapX, mapY, mapSize, mapSize, 0xFF38A854);

        int cxPx = mapX + (int) Mth.clamp((0.5 + (centerX - origin.getX()) / 600.0) * mapSize, 12, mapSize - 12);
        int cyPx = mapY + (int) Mth.clamp((0.5 + (centerZ - origin.getZ()) / 600.0) * mapSize, 12, mapSize - 12);

        // Рисуем кольца каждой стадии
        for (int s = 0; s < totalStages; s++) {
            float frac = (float) (totalStages - s) / totalStages;
            int radPx = Math.max(5, (int) ((startRadius / 300.0F) * (mapSize * 0.44F) * frac));
            int col = (s == 0) ? 0xFF38F068 : 0xAAEAD842;
            drawCircleDots(g, cxPx, cyPx, radPx, col);
        }
        g.fill(cxPx - 2, cyPx - 2, cxPx + 3, cyPx + 3, 0xFFFFFFFF);

        g.drawString(this.font, String.format("§7Центр: §f%.0f, %.0f §7(ЛКМ)", centerX, centerZ), mapX, mapY + mapSize + 6, 0xFFFFFF);

        // Предпросмотр прогрессии урона x2 на каждой стадии!
        int rx = mapX + mapSize + 14;
        StringBuilder sb = new StringBuilder("§cУрон ×2: §f");
        for (int s = 0; s < Math.min(totalStages, 5); s++) {
            if (s > 0) sb.append("→");
            sb.append(String.format("%.1f", baseDmg * (1 << s)));
        }
        g.drawString(this.font, sb.toString(), rx, panelTop + 147, 0xFFFFFF);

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
