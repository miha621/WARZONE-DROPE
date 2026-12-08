package com.warzone.drop.client;

import com.warzone.drop.data.GasZoneManager;
import com.warzone.drop.network.ConfigureLootC2SPacket;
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
 * Компьютер управления Станциями покупок и Тактическими ящиками лута (Warzone v3.6.0):
 * - Авто-спавн станций покупок и ящиков внутри газовой зоны (вручную кнопкой или автоматически при старте матча).
 * - Клик ЛКМ по спутниковой карте мгновенно ставит станцию покупок или синий/золотой ящик в выбранную точку!
 * - Мгновенная очистка всех заспавненных объектов одной кнопкой.
 */
public class LootControlScreen extends Screen {
    private final BlockPos origin;

    private boolean autoSpawn;
    private int shopCount;
    private int boxCount;
    private int legendaryPct;
    private int clickPlaceMode = 0; // 0 = Станция покупок, 1 = Синий ящик, 2 = Золотой ящик
    private double mapViewRadius = 260.0;

    private int panelLeft, panelTop, panelW, panelH;
    private int mapX, mapY, mapSize = 154;

    private EditBox shopBox, crateBox, legBox;
    private Button autoBtn, clickModeBtn;

    public LootControlScreen(BlockPos origin) {
        super(Component.literal("Станции покупок и ящики лута"));
        this.origin = origin;
        this.autoSpawn = ClientDropState.lootAutoSpawn;
        this.shopCount = ClientDropState.lootBuyStationCount;
        this.boxCount = ClientDropState.lootSupplyBoxCount;
        this.legendaryPct = ClientDropState.lootLegendaryPct;
        float startR = ClientDropState.zoneActive ? ClientDropState.zoneCurrentRadius : GasZoneManager.cfgStartRadius;
        this.mapViewRadius = Mth.clamp(startR * 1.25, 80.0, 2000.0);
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

        // Кнопки зума карты (+ / -)
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> adjustZoom(0.75))
                .bounds(mapX + mapSize - 34, mapY + mapSize + 5, 16, 16).build());
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> adjustZoom(1.35))
                .bounds(mapX + mapSize - 16, mapY + mapSize + 5, 16, 16).build());

        // Переключатель режима клика ЛКМ по карте
        this.clickModeBtn = this.addRenderableWidget(Button.builder(getClickModeLabel(), b -> {
            clickPlaceMode = (clickPlaceMode + 1) % 3;
            b.setMessage(getClickModeLabel());
        }).bounds(mapX, mapY + mapSize + 24, mapSize, 17).build());

        // Быстрые вкладки к Высадке, Зоне и ГУЛАГу
        int tabW = 50;
        this.addRenderableWidget(Button.builder(Component.literal("§e✈ Выс."), b ->
                Minecraft.getInstance().setScreen(new FlightControlScreen(origin)))
                .bounds(mapX, mapY + mapSize + 45, tabW, 17).build());
        this.addRenderableWidget(Button.builder(Component.literal("§2☢ Зона"), b ->
                Minecraft.getInstance().setScreen(new ZoneControlScreen(origin)))
                .bounds(mapX + tabW + 2, mapY + mapSize + 45, tabW, 17).build());
        this.addRenderableWidget(Button.builder(Component.literal("§c⛓ ГУЛ."), b ->
                Minecraft.getInstance().setScreen(new GulagControlScreen(origin)))
                .bounds(mapX + (tabW + 2) * 2, mapY + mapSize + 45, tabW, 17).build());

        // Правая колонка настроек
        int rx = mapX + mapSize + 12;
        int rw = panelLeft + panelW - 12 - rx;
        int fieldW = 58;

        this.autoBtn = this.addRenderableWidget(Button.builder(getAutoLabel(), b -> {
            autoSpawn = !autoSpawn;
            b.setMessage(getAutoLabel());
        }).bounds(rx, panelTop + 28, rw, 18).build());

        this.shopBox  = makeBox(rx + rw - fieldW, panelTop + 56, fieldW, String.valueOf(shopCount));
        this.crateBox = makeBox(rx + rw - fieldW, panelTop + 78, fieldW, String.valueOf(boxCount));
        this.legBox   = makeBox(rx + rw - fieldW, panelTop + 100, fieldW, String.valueOf(legendaryPct));

        // Действия
        this.addRenderableWidget(Button.builder(Component.literal("§eСохранить настройки"), b -> {
            readFields();
            ModMessages.sendToServer(new ConfigureLootC2SPacket(
                    autoSpawn, shopCount, boxCount, legendaryPct,
                    ConfigureLootC2SPacket.MODE_SAVE, 0, 0, 0));
            this.onClose();
        }).bounds(rx, panelTop + 156, rw, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("§a⚡ ЗАСПАВНИТЬ НА КАРТЕ"), b -> {
            readFields();
            ModMessages.sendToServer(new ConfigureLootC2SPacket(
                    autoSpawn, shopCount, boxCount, legendaryPct,
                    ConfigureLootC2SPacket.MODE_SPAWN_NOW, 0, 0, 0));
        }).bounds(rx, panelTop + 179, rw, 22).build());

        this.addRenderableWidget(Button.builder(Component.literal("§c🗑 Очистить все станции и ящики"), b -> {
            readFields();
            ModMessages.sendToServer(new ConfigureLootC2SPacket(
                    autoSpawn, shopCount, boxCount, legendaryPct,
                    ConfigureLootC2SPacket.MODE_CLEAR, 0, 0, 0));
        }).bounds(rx, panelTop + 206, rw, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> this.onClose())
                .bounds(rx, panelTop + 232, rw, 18).build());
    }

    private EditBox makeBox(int x, int y, int w, String val) {
        EditBox box = new EditBox(this.font, x, y, w, 16, Component.literal(""));
        box.setMaxLength(4);
        box.setValue(val);
        this.addRenderableWidget(box);
        return box;
    }

    private Component getAutoLabel() {
        return Component.literal("Авто-спавн при старте: " + (autoSpawn ? "§aВКЛ" : "§cВЫКЛ"));
    }

    private Component getClickModeLabel() {
        return switch (clickPlaceMode) {
            case 1 -> Component.literal("ЛКМ: §b+Синий ящик");
            case 2 -> Component.literal("ЛКМ: §6+Золотой ящик");
            default -> Component.literal("ЛКМ: §3+Станция покупок");
        };
    }

    private void rebuildMap() {
        double cx = ClientDropState.zoneActive ? ClientDropState.zoneCenterX
                : (GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterX : origin.getX());
        double cz = ClientDropState.zoneActive ? ClientDropState.zoneCenterZ
                : (GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterZ : origin.getZ());
        TacticalMapRenderer.rebuildTerrain(cx, cz, mapViewRadius);
    }

    private void adjustZoom(double factor) {
        double next = Mth.clamp(mapViewRadius * factor, 40.0, 4000.0);
        if (Math.abs(next - mapViewRadius) > 1.0) {
            mapViewRadius = next;
            rebuildMap();
        }
    }

    private void readFields() {
        shopCount = Mth.clamp(parseI(shopBox.getValue(), shopCount), 0, 24);
        boxCount = Mth.clamp(parseI(crateBox.getValue(), boxCount), 0, 120);
        legendaryPct = Mth.clamp(parseI(legBox.getValue(), legendaryPct), 0, 100);
    }

    private int parseI(String s, int fb) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return fb; } }

    private double getViewCenterX() {
        return ClientDropState.zoneActive ? ClientDropState.zoneCenterX
                : (GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterX : origin.getX());
    }

    private double getViewCenterZ() {
        return ClientDropState.zoneActive ? ClientDropState.zoneCenterZ
                : (GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterZ : origin.getZ());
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
            int wx = (int) Math.round(TacticalMapRenderer.pxToWorld(mouseX, getViewCenterX(), mapViewRadius, mapX, mapSize));
            int wz = (int) Math.round(TacticalMapRenderer.pxToWorld(mouseY, getViewCenterZ(), mapViewRadius, mapY, mapSize));
            readFields();
            ModMessages.sendToServer(new ConfigureLootC2SPacket(
                    autoSpawn, shopCount, boxCount, legendaryPct,
                    ConfigureLootC2SPacket.MODE_PLACE_SINGLE, wx, wz, clickPlaceMode));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.fill(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH, 0xEE0B141A);
        g.renderOutline(panelLeft, panelTop, panelW, panelH, 0xFF38C8F0);
        g.fill(panelLeft + 1, panelTop + 1, panelLeft + panelW - 1, panelTop + 22, 0xFF102430);
        g.drawCenteredString(this.font, "§b🛒 ПУЛЬТ ЛУТА И СТАНЦИЙ ПОКУПОК (АВТО-СПАВН)", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        double vCx = getViewCenterX();
        double vCz = getViewCenterZ();

        TacticalMapRenderer.renderMapBaseAndOverlays(
                g, this.font, mapX, mapY, mapSize,
                vCx, vCz, mapViewRadius,
                mouseX, mouseY, 0xFF38C8F0
        );

        // Контур газовой зоны (область авто-спавна)
        float zR = ClientDropState.zoneActive ? ClientDropState.zoneCurrentRadius : GasZoneManager.cfgStartRadius;
        int zPxX = TacticalMapRenderer.worldToPx(vCx, vCx, mapViewRadius, mapX, mapSize);
        int zPxY = TacticalMapRenderer.worldToPx(vCz, vCz, mapViewRadius, mapY, mapSize);
        float zRadPx = (float) ((zR / (mapViewRadius * 2.0)) * mapSize);
        if (zRadPx >= 3.0F && zRadPx <= mapSize * 1.5F) {
            TacticalMapRenderer.drawCircle(g, zPxX, zPxY, zRadPx, mapX, mapY, mapSize, 0xAA38F068, false, 1);
        }

        g.drawString(this.font, "§bЛКМ §7— поставить на карте", mapX, mapY + mapSize + 9, 0xFFFFFF);

        int rx = mapX + mapSize + 12;
        g.drawString(this.font, "§bСтанций покупок §7(0-24):", rx, panelTop + 60, 0xFFFFFF);
        g.drawString(this.font, "§eЯщиков с лутом §7(0-120):", rx, panelTop + 82, 0xFFFFFF);
        g.drawString(this.font, "§6Шанс золотого §7(%):", rx, panelTop + 104, 0xFFFFFF);

        // Текущая статистика на карте
        String stats = String.format("§7На карте: §b%d станц. §7| §e%d ящиков",
                ClientDropState.lootShopXs.length, ClientDropState.lootBoxXs.length);
        g.drawString(this.font, stats, rx, panelTop + 124, 0xFFFFFF);
        g.drawString(this.font, "§7Лут: §a$200–$600§7, пластины, фильтры, БПЛА", rx, panelTop + 136, 0xAAAAAA);
        g.drawString(this.font, "§cБез шприцов §7(шприц — только в магазине)", rx, panelTop + 145, 0xAAAAAA);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
