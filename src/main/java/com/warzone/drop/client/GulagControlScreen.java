package com.warzone.drop.client;

import com.warzone.drop.data.GasZoneManager;
import com.warzone.drop.entity.GulagBossEntity;
import com.warzone.drop.network.ConfigureGulagC2SPacket;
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
 * 3D Компьютер настройки ГУЛАГа (Warzone v3.5.5):
 * - Детализированная спутниковая карта мира с показом кольца зоны газа и контура крепости ГУЛАГ!
 * - Клик ЛКМ по карте выбирает точное место, где будет стоять ГУЛАГ!
 * - Настройка здоровья Босса ГУЛАГа от 0 до бесконечности (∞), с кнопкой мгновенного переключения ∞
 *   и поддержкой любых чисел (даже выше ванильного лимита 1024 HP)!
 */
public class GulagControlScreen extends Screen {
    private final BlockPos origin;

    private int gulagX, gulagY, gulagZ;
    private boolean gulagEnabled;
    private boolean customCoords;
    private boolean customBuilding;
    private boolean autoSurfaceY;
    private double bossMaxHp;
    private boolean bossInfiniteHp;
    private double mapViewRadius = 260.0;

    private int panelLeft, panelTop, panelW, panelH;
    private int mapX, mapY, mapSize = 154;

    private EditBox xBox, yBox, zBox, bossHpBox;
    private Button enabledBtn, modeBtn, buildTypeBtn, autoYBtn, bossInfBtn;

    public GulagControlScreen(BlockPos origin) {
        super(Component.literal("Пульт управления ГУЛАГом"));
        this.origin = origin;
        this.gulagEnabled = ClientDropState.gulagEnabled;
        this.customCoords = ClientDropState.gulagCustomCoords;
        this.customBuilding = ClientDropState.gulagCustomBuilding;
        this.autoSurfaceY = ClientDropState.gulagAutoSurfaceY;
        this.bossMaxHp = Math.max(0.0D, ClientDropState.gulagBossMaxHp);
        this.bossInfiniteHp = ClientDropState.gulagBossInfiniteHp;
        if (ClientDropState.gulagMapBuilt || ClientDropState.gulagCustomCoords) {
            this.gulagX = ClientDropState.gulagMapX;
            this.gulagY = ClientDropState.gulagMapY;
            this.gulagZ = ClientDropState.gulagMapZ;
        } else {
            this.gulagX = origin.getX() + 60;
            this.gulagY = origin.getY();
            this.gulagZ = origin.getZ() + 60;
        }
    }

    @Override
    protected void init() {
        super.init();
        panelW = Math.min(474, this.width - 10);
        panelH = Math.min(276, this.height - 10);
        panelLeft = (this.width - panelW) / 2;
        panelTop = (this.height - panelH) / 2;

        mapX = panelLeft + 12;
        mapY = panelTop + 30;

        rebuildMap();

        // Кнопки зума карты (+ / -) и "Моя позиция" под картой
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> adjustZoom(0.75))
                .bounds(mapX + mapSize - 34, mapY + mapSize + 5, 16, 16).build());
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> adjustZoom(1.35))
                .bounds(mapX + mapSize - 16, mapY + mapSize + 5, 16, 16).build());

        this.addRenderableWidget(Button.builder(Component.literal("Поставить на моей позиции"), b -> {
            gulagX = origin.getX();
            gulagY = origin.getY();
            gulagZ = origin.getZ();
            customCoords = true;
            xBox.setValue(String.valueOf(gulagX));
            yBox.setValue(String.valueOf(gulagY));
            zBox.setValue(String.valueOf(gulagZ));
            modeBtn.setMessage(getModeLabel());
            rebuildMap();
        }).bounds(mapX, mapY + mapSize + 24, mapSize, 17).build());

        // Быстрые вкладки к Высадке, Зоне и Луту/Магазинам
        int tabW = 50;
        this.addRenderableWidget(Button.builder(Component.literal("§e✈ Выс."), b ->
                Minecraft.getInstance().setScreen(new FlightControlScreen(origin)))
                .bounds(mapX, mapY + mapSize + 45, tabW, 17).build());
        this.addRenderableWidget(Button.builder(Component.literal("§2☢ Зона"), b ->
                Minecraft.getInstance().setScreen(new ZoneControlScreen(origin)))
                .bounds(mapX + tabW + 2, mapY + mapSize + 45, tabW, 17).build());
        this.addRenderableWidget(Button.builder(Component.literal("§6🛒 Лут"), b ->
                Minecraft.getInstance().setScreen(new LootControlScreen(origin)))
                .bounds(mapX + (tabW + 2) * 2, mapY + mapSize + 45, tabW, 17).build());

        // Правая колонка настроек
        int rx = mapX + mapSize + 12;
        int rw = panelLeft + panelW - 12 - rx;
        int halfW = (rw - 4) / 2;

        this.enabledBtn = this.addRenderableWidget(Button.builder(getEnabledLabel(), b -> {
            gulagEnabled = !gulagEnabled;
            b.setMessage(getEnabledLabel());
        }).bounds(rx, panelTop + 26, rw, 16).build());

        this.modeBtn = this.addRenderableWidget(Button.builder(getModeLabel(), b -> {
            customCoords = !customCoords;
            b.setMessage(getModeLabel());
        }).bounds(rx, panelTop + 45, rw, 16).build());

        this.buildTypeBtn = this.addRenderableWidget(Button.builder(getBuildTypeLabel(), b -> {
            customBuilding = !customBuilding;
            b.setMessage(getBuildTypeLabel());
        }).bounds(rx, panelTop + 64, rw, 16).build());

        // Координаты X, Y, Z + Авто Y
        int coordY = panelTop + 95;
        int boxW = 62;
        this.xBox = makeBox(rx + 14, coordY, boxW, 15, 10, String.valueOf(gulagX));
        this.zBox = makeBox(rx + 96, coordY, boxW, 15, 10, String.valueOf(gulagZ));

        int yRow = panelTop + 114;
        this.yBox = makeBox(rx + 14, yRow, boxW, 15, 10, String.valueOf(gulagY));
        this.autoYBtn = this.addRenderableWidget(Button.builder(getAutoYLabel(), b -> {
            autoSurfaceY = !autoSurfaceY;
            b.setMessage(getAutoYLabel());
        }).bounds(rx + 82, yRow, rw - 82, 15).build());

        // Настройка ХП Босса ГУЛАГа (от 0 до бесконечности ∞!)
        int hpRow = panelTop + 145;
        int infBtnW = 74;
        String initHpStr = bossInfiniteHp ? "∞" : formatEditableHp(bossMaxHp);
        this.bossHpBox = makeBox(rx, hpRow, rw - infBtnW - 4, 16, 18, initHpStr);
        this.bossHpBox.setResponder(val -> {
            String t = val.trim().toLowerCase();
            if (t.equals("∞") || t.equals("inf") || t.equals("infinity") || t.startsWith("беск")) {
                if (!bossInfiniteHp) {
                    bossInfiniteHp = true;
                    if (bossInfBtn != null) bossInfBtn.setMessage(getBossInfLabel());
                }
            } else if (!t.isEmpty()) {
                if (bossInfiniteHp) {
                    bossInfiniteHp = false;
                    if (bossInfBtn != null) bossInfBtn.setMessage(getBossInfLabel());
                }
            }
        });

        this.bossInfBtn = this.addRenderableWidget(Button.builder(getBossInfLabel(), b -> {
            if (!bossInfiniteHp) {
                parseBossHpInput();
                bossInfiniteHp = true;
                bossHpBox.setValue("∞");
            } else {
                bossInfiniteHp = false;
                bossHpBox.setValue(formatEditableHp(bossMaxHp));
            }
            b.setMessage(getBossInfLabel());
        }).bounds(rx + rw - infBtnW, hpRow, infBtnW, 16).build());

        // Сохранить / Построить сейчас / Удалить арену / Авто-позиция / Закрыть
        this.addRenderableWidget(Button.builder(Component.literal("§eСохранить настройки ГУЛАГа"), b -> {
            readFields();
            ModMessages.sendToServer(new ConfigureGulagC2SPacket(
                    gulagX, gulagY, gulagZ, gulagEnabled, customCoords, customBuilding, autoSurfaceY,
                    bossMaxHp, bossInfiniteHp, ConfigureGulagC2SPacket.MODE_SAVE));
            this.onClose();
        }).bounds(rx, panelTop + 178, rw, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("§a🏛 ПОСТРОИТЬ ГУЛАГ СЕЙЧАС"), b -> {
            readFields();
            customCoords = true;
            ModMessages.sendToServer(new ConfigureGulagC2SPacket(
                    gulagX, gulagY, gulagZ, gulagEnabled, true, customBuilding, autoSurfaceY,
                    bossMaxHp, bossInfiniteHp, ConfigureGulagC2SPacket.MODE_BUILD_NOW));
            this.onClose();
        }).bounds(rx, panelTop + 199, rw, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("§c🗑 Удалить арену с карты"), b -> {
            readFields();
            ModMessages.sendToServer(new ConfigureGulagC2SPacket(
                    gulagX, gulagY, gulagZ, gulagEnabled, false, false, true,
                    bossMaxHp, bossInfiniteHp, ConfigureGulagC2SPacket.MODE_DELETE_ARENA));
            this.onClose();
        }).bounds(rx, panelTop + 222, rw, 17).build());

        this.addRenderableWidget(Button.builder(Component.literal("§7↺ Авто-позиция"), b -> {
            readFields();
            ModMessages.sendToServer(new ConfigureGulagC2SPacket(
                    gulagX, gulagY, gulagZ, gulagEnabled, false, false, true,
                    bossMaxHp, bossInfiniteHp, ConfigureGulagC2SPacket.MODE_RESET_AUTO));
            this.onClose();
        }).bounds(rx, panelTop + 242, halfW, 17).build());

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> this.onClose())
                .bounds(rx + halfW + 4, panelTop + 242, halfW, 17).build());
    }

    private EditBox makeBox(int x, int y, int w, int h, int maxLen, String val) {
        EditBox box = new EditBox(this.font, x, y, w, h, Component.literal(""));
        box.setMaxLength(maxLen);
        box.setValue(val);
        this.addRenderableWidget(box);
        return box;
    }

    private String formatEditableHp(double hp) {
        if (Double.isNaN(hp) || hp <= 0.0D) return "0";
        if (Math.abs(hp - Math.rint(hp)) < 1e-6 && hp < 9.0e15) {
            return String.valueOf((long) Math.rint(hp));
        }
        return GulagBossEntity.formatHp(hp);
    }

    private Component getEnabledLabel() {
        return Component.literal("Статус ГУЛАГа: " + (gulagEnabled ? "§aВКЛЮЧЁН" : "§cВЫКЛЮЧЕН"));
    }

    private Component getModeLabel() {
        return Component.literal("Позиция: " + (customCoords ? "§eСВОЯ ТОЧКА (X/Z)" : "§bАВТО (у зоны)"));
    }

    private Component getBuildTypeLabel() {
        return Component.literal("Арена: " + (customBuilding ? "§6Своя постройка (не строить)" : "§aАвто-крепость Верданска"));
    }

    private Component getAutoYLabel() {
        return Component.literal(autoSurfaceY ? "§aВысота: По земле" : "§eВысота: Свой Y");
    }

    private Component getBossInfLabel() {
        return Component.literal(bossInfiniteHp ? "§d∞ БЕСКОН." : "§7∞ Выкл");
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

    private void parseBossHpInput() {
        String raw = bossHpBox.getValue().trim().replace(',', '.');
        String low = raw.toLowerCase();
        if (low.equals("∞") || low.equals("inf") || low.equals("infinity") || low.startsWith("беск")) {
            bossInfiniteHp = true;
            return;
        }
        try {
            double parsed = Double.parseDouble(raw);
            if (Double.isInfinite(parsed) && parsed > 0) {
                bossInfiniteHp = true;
            } else if (!Double.isNaN(parsed)) {
                bossInfiniteHp = false;
                bossMaxHp = Math.max(0.0D, parsed);
            }
        } catch (Exception ignored) {
            // Если поле пустое или неверный текст — оставляем прошлое корректное значение
        }
    }

    private void readFields() {
        gulagX = parseI(xBox.getValue(), gulagX);
        gulagY = parseI(yBox.getValue(), gulagY);
        gulagZ = parseI(zBox.getValue(), gulagZ);
        parseBossHpInput();
    }

    private int parseI(String s, int fb) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return fb; } }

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
            gulagX = (int) Math.round(TacticalMapRenderer.pxToWorld(mouseX, origin.getX(), mapViewRadius, mapX, mapSize));
            gulagZ = (int) Math.round(TacticalMapRenderer.pxToWorld(mouseY, origin.getZ(), mapViewRadius, mapY, mapSize));
            customCoords = true;
            xBox.setValue(String.valueOf(gulagX));
            zBox.setValue(String.valueOf(gulagZ));
            modeBtn.setMessage(getModeLabel());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.fill(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH, 0xEE140B0C);
        g.renderOutline(panelLeft, panelTop, panelW, panelH, 0xFFE84842);
        g.fill(panelLeft + 1, panelTop + 1, panelLeft + panelW - 1, panelTop + 22, 0xFF281214);
        g.drawCenteredString(this.font, "§c⛓ ПУЛЬТ УПРАВЛЕНИЯ ГУЛАГОМ (ПОЗИЦИЯ И БОСС)", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        // 1. Детализированная 160x160 спутниково-топографическая карта
        TacticalMapRenderer.renderMapBaseAndOverlays(
                g, this.font, mapX, mapY, mapSize,
                origin.getX(), origin.getZ(), mapViewRadius,
                mouseX, mouseY, 0xFFE84842
        );

        // 2. Предпросмотр кольца газовой зоны поверх карты
        double zCx = ClientDropState.zoneActive ? ClientDropState.zoneCenterX
                : (GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterX : origin.getX());
        double zCz = ClientDropState.zoneActive ? ClientDropState.zoneCenterZ
                : (GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterZ : origin.getZ());
        float zR = ClientDropState.zoneActive ? ClientDropState.zoneCurrentRadius : GasZoneManager.cfgStartRadius;
        int zPxX = TacticalMapRenderer.worldToPx(zCx, origin.getX(), mapViewRadius, mapX, mapSize);
        int zPxY = TacticalMapRenderer.worldToPx(zCz, origin.getZ(), mapViewRadius, mapY, mapSize);
        float zRadPx = (float) ((zR / (mapViewRadius * 2.0)) * mapSize);
        if (zRadPx >= 3.0F && zRadPx <= mapSize * 1.5F) {
            TacticalMapRenderer.drawCircle(g, zPxX, zPxY, zRadPx, mapX, mapY, mapSize, 0xAA38F068, false, 1);
        }

        // 3. Предпросмотр выбранной точки крепости ГУЛАГ
        int curGx = parseI(xBox.getValue(), gulagX);
        int curGz = parseI(zBox.getValue(), gulagZ);
        int gxPx = TacticalMapRenderer.worldToPx(curGx, origin.getX(), mapViewRadius, mapX, mapSize);
        int gzPx = TacticalMapRenderer.worldToPx(curGz, origin.getZ(), mapViewRadius, mapY, mapSize);
        if (TacticalMapRenderer.isInside(gxPx, gzPx, mapX, mapY, mapSize)) {
            int hw = Math.max(4, (int) Math.round((11.0 / (mapViewRadius * 2.0)) * mapSize));
            int hh = Math.max(6, (int) Math.round((27.0 / (mapViewRadius * 2.0)) * mapSize));
            int x0 = Mth.clamp(gxPx - hw, mapX + 1, mapX + mapSize - 2);
            int y0 = Mth.clamp(gzPx - hh, mapY + 1, mapY + mapSize - 2);
            int x1 = Mth.clamp(gxPx + hw, mapX + 2, mapX + mapSize - 1);
            int y1 = Mth.clamp(gzPx + hh, mapY + 2, mapY + mapSize - 1);
            g.fill(x0, y0, x1, y1, 0x66D82828);
            g.renderOutline(x0, y0, Math.max(2, x1 - x0), Math.max(2, y1 - y0), 0xFFFFD842);
            g.fill(gxPx - 2, gzPx - 2, gxPx + 3, gzPx + 3, 0xFFFF4238);
        }

        g.drawString(this.font, "§cЛКМ по карте §7— точка ГУЛАГа", mapX, mapY + mapSize + 9, 0xFFFFFF);

        int rx = mapX + mapSize + 12;
        g.drawString(this.font, "§7Координаты центра арены:", rx, panelTop + 84, 0xFFFFFF);
        g.drawString(this.font, "§7X:", rx + 2, panelTop + 98, 0xFFFFFF);
        g.drawString(this.font, "§7Z:", rx + 84, panelTop + 98, 0xFFFFFF);
        g.drawString(this.font, "§7Y:", rx + 2, panelTop + 117, 0xFFFFFF);

        // Заголовок настройки ХП Босса
        g.drawString(this.font, "§c☠ ХП Босса ГУЛАГа §7(0 — ∞):", rx, panelTop + 134, 0xFFFFFF);

        // Памятка о полной защите от газа
        g.drawString(this.font, "§a✔ Внутри ГУЛАГа нет газа даже за зоной", rx, panelTop + 165, 0xFFFFFF);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
